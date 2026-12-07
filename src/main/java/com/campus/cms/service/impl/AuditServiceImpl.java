package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.cms.common.ArticleStatus;
import com.campus.cms.common.PageResult;
import com.campus.cms.context.UserContext;
import com.campus.cms.entity.CmsArticle;
import com.campus.cms.entity.CmsArticleFlow;
import com.campus.cms.entity.CmsAuditRecord;
import com.campus.cms.entity.CmsAuditTask;
import com.campus.cms.entity.CmsOfflineApply;
import com.campus.cms.exception.BusinessException;
import com.campus.cms.mapper.CmsArticleFlowMapper;
import com.campus.cms.mapper.CmsArticleMapper;
import com.campus.cms.mapper.CmsAuditRecordMapper;
import com.campus.cms.mapper.CmsAuditTaskMapper;
import com.campus.cms.mapper.CmsOfflineApplyMapper;
import com.campus.cms.mapper.SysUserMapper;
import com.campus.cms.service.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 审核与发布流转实现（乙·M3）。
 *
 * <p><b>回避原则</b>在两处同时拦截：
 * <ul>
 *   <li>SQL 层：待办列表直接排除 {@code a.author_id = 当前用户}</li>
 *   <li>Service 层：审批前再校验一次，防止绕过列表直接调接口</li>
 * </ul>
 * 只做前端置灰是不够的，接口可以被直接调用
 */
@Service
public class AuditServiceImpl implements AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditServiceImpl.class);

    /** 审批节点编码 */
    private static final String NODE_EDITOR = "EDITOR";
    private static final String NODE_CHIEF = "CHIEF";

    /** 任务状态 */
    private static final int TASK_PENDING = 0;
    private static final int TASK_DONE = 1;

    @Autowired
    private CmsAuditTaskMapper taskMapper;

    @Autowired
    private CmsAuditRecordMapper recordMapper;

    @Autowired
    private CmsArticleFlowMapper flowMapper;

    @Autowired
    private CmsArticleMapper articleMapper;

    @Autowired
    private CmsOfflineApplyMapper offlineApplyMapper;

    @Autowired
    private SysUserMapper userMapper;

    @Override
    public void createFirstTask(Long articleId, String authorName) {
        // 幂等保护：同一篇文章已有待办的初审任务就不再重复创建，
        // 避免重复点击「提交审核」生成两条待办、被两个人各批一次
        long exists = taskMapper.selectCount(new LambdaQueryWrapper<CmsAuditTask>()
                .eq(CmsAuditTask::getArticleId, articleId)
                .eq(CmsAuditTask::getStatus, TASK_PENDING));
        if (exists > 0) {
            log.debug("文章 {} 已有待办任务，跳过创建", articleId);
            return;
        }

        CmsAuditTask task = new CmsAuditTask();
        task.setArticleId(articleId);
        task.setNodeCode(NODE_EDITOR);
        task.setAssigneeRole(NODE_EDITOR);
        task.setStatus(TASK_PENDING);
        taskMapper.insert(task);
        log.debug("为文章 {} 生成一级审批任务 taskId={}", articleId, task.getTaskId());
    }

    @Override
    public List<CmsAuditTask> myTasks(Long userId) {
        return taskMapper.selectMyTasks(userId, roleFilterFor(userId));
    }

    @Override
    public long myTaskCount(Long userId) {
        return taskMapper.countMyTasks(userId, roleFilterFor(userId));
    }

    /**
     * 待办列表的角色过滤条件。
     *
     * <p>普通角色只看到分配给自己角色的任务；超级管理员（ADMIN）返回 null，
     * 表示不限节点角色——否则管理员登录后待办永远是空的，因为它既不是 EDITOR 也不是 CHIEF。
     */
    private String roleFilterFor(Long userId) {
        if (userId == null) {
            return null;
        }
        List<String> roles = userMapper.selectRoleCodesByUserId(userId);
        if (roles != null && roles.contains("ADMIN")) {
            return null;
        }
        return roles == null || roles.isEmpty() ? null : roles.get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(Long taskId, String opinion) {
        CmsAuditTask task = loadPendingTask(taskId);
        CmsArticle article = loadArticle(task.getArticleId());
        Long auditorId = currentUserId();

        checkAvoidance(article, auditorId);
        checkTaskRole(task, auditorId);

        // ① 关闭当前任务
        CmsAuditTask finish = new CmsAuditTask();
        finish.setTaskId(taskId);
        finish.setStatus(TASK_DONE);
        finish.setFinishTime(LocalDateTime.now());
        taskMapper.updateById(finish);

        // ② 写审批记录（含审批耗时，可用于统计审批效率）
        writeRecord(task, article, auditorId, 1, opinion);

        // ③ 改文章状态 + ④ 生成下一级任务或发布
        if (NODE_EDITOR.equals(task.getNodeCode())) {
            CmsAuditTask next = new CmsAuditTask();
            next.setArticleId(article.getArticleId());
            next.setNodeCode(NODE_CHIEF);
            next.setAssigneeRole(NODE_CHIEF);
            next.setStatus(TASK_PENDING);
            taskMapper.insert(next);

            changeStatus(article, ArticleStatus.REVIEWING,
                    "初审通过，转总编终审", auditorId);
        } else {
            CmsArticle patch = new CmsArticle();
            patch.setArticleId(article.getArticleId());
            patch.setStatus(ArticleStatus.PUBLISHED);
            patch.setPublishTime(LocalDateTime.now());
            articleMapper.updateById(patch);

            writeFlow(article.getArticleId(), article.getStatus(), ArticleStatus.PUBLISHED,
                    auditorId, "终审通过，发布");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(Long taskId, String opinion) {
        if (!StringUtils.hasText(opinion)) {
            throw new BusinessException("驳回必须填写审核意见");
        }
        CmsAuditTask task = loadPendingTask(taskId);
        CmsArticle article = loadArticle(task.getArticleId());
        Long auditorId = currentUserId();

        checkAvoidance(article, auditorId);
        checkTaskRole(task, auditorId);

        // ① 关闭当前任务
        CmsAuditTask finish = new CmsAuditTask();
        finish.setTaskId(taskId);
        finish.setStatus(TASK_DONE);
        finish.setFinishTime(LocalDateTime.now());
        taskMapper.updateById(finish);

        // ② 作废该文章其余待办（例如驳回后不该还留着终审任务）
        List<CmsAuditTask> others = taskMapper.selectList(new LambdaQueryWrapper<CmsAuditTask>()
                .eq(CmsAuditTask::getArticleId, article.getArticleId())
                .eq(CmsAuditTask::getStatus, TASK_PENDING));
        for (CmsAuditTask other : others) {
            CmsAuditTask cancel = new CmsAuditTask();
            cancel.setTaskId(other.getTaskId());
            cancel.setStatus(2);
            cancel.setFinishTime(LocalDateTime.now());
            taskMapper.updateById(cancel);
        }

        // ③ 写审批记录
        writeRecord(task, article, auditorId, 2, opinion);

        // ④ 文章置为已驳回
        changeStatus(article, ArticleStatus.REJECTED,
                task.getNodeCode() + " 驳回：" + opinion, auditorId);
    }

    @Override
    public List<CmsAuditRecord> records(Long articleId) {
        List<CmsAuditRecord> records = recordMapper.selectList(
                new LambdaQueryWrapper<CmsAuditRecord>()
                        .eq(CmsAuditRecord::getArticleId, articleId)
                        .orderByAsc(CmsAuditRecord::getRecordId));
        records.forEach(r -> {
            if (r.getAuditorId() != null) {
                var auditor = userMapper.selectById(r.getAuditorId());
                if (auditor != null) {
                    r.setAuditorName(auditor.getUsername());
                }
            }
        });
        return records;
    }

    @Override
    public List<CmsArticleFlow> flows(Long articleId) {
        return flowMapper.selectList(new LambdaQueryWrapper<CmsArticleFlow>()
                .eq(CmsArticleFlow::getArticleId, articleId)
                .orderByAsc(CmsArticleFlow::getFlowId));
    }

    // ------------------------------------------------------------------
    // 下线申请
    // ------------------------------------------------------------------

    @Override
    public PageResult<CmsOfflineApply> offlinePage(int page, int size, Integer status) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;

        List<CmsOfflineApply> records = offlineApplyMapper.selectApplyList(status, offset, safeSize);
        long total = offlineApplyMapper.countApplyList(status);
        long pages = safeSize == 0 ? 0 : (total + safeSize - 1) / safeSize;
        return new PageResult<>(records, total, safePage, safeSize, pages);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long applyOffline(Long articleId, String reason) {
        if (!StringUtils.hasText(reason)) {
            throw new BusinessException("请填写下线理由");
        }
        CmsArticle article = loadArticle(articleId);
        if (!ArticleStatus.canApplyOffline(article.getStatus())) {
            throw new BusinessException("只有「已发布」的文章才能申请下线，当前状态："
                    + ArticleStatus.name(article.getStatus()));
        }

        Long exists = offlineApplyMapper.selectCount(new LambdaQueryWrapper<CmsOfflineApply>()
                .eq(CmsOfflineApply::getArticleId, articleId)
                .eq(CmsOfflineApply::getStatus, 0));
        if (exists != null && exists > 0) {
            throw new BusinessException("该文章已有一条待审批的下线申请，请勿重复提交");
        }

        CmsOfflineApply apply = new CmsOfflineApply();
        apply.setArticleId(articleId);
        apply.setApplicantId(currentUserId());
        apply.setReason(reason.trim());
        apply.setStatus(0);
        offlineApplyMapper.insert(apply);
        return apply.getApplyId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveOffline(Long applyId, String opinion) {
        CmsOfflineApply apply = loadPendingApply(applyId);
        Long approverId = currentUserId();

        // 回避原则：申请人不能审批自己的下线申请
        if (approverId.equals(apply.getApplicantId())) {
            throw new BusinessException(403, "回避原则：不能审批自己提交的下线申请");
        }

        CmsArticle article = loadArticle(apply.getArticleId());

        CmsOfflineApply patch = new CmsOfflineApply();
        patch.setApplyId(applyId);
        patch.setStatus(1);
        patch.setApproverId(approverId);
        patch.setApproveOpinion(StringUtils.hasText(opinion) ? opinion : "同意下线");
        patch.setApproveTime(LocalDateTime.now());
        offlineApplyMapper.updateById(patch);

        changeStatus(article, ArticleStatus.OFFLINE,
                "下线申请通过：" + (StringUtils.hasText(opinion) ? opinion : "同意下线"), approverId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectOffline(Long applyId, String opinion) {
        CmsOfflineApply apply = loadPendingApply(applyId);
        Long approverId = currentUserId();

        if (approverId.equals(apply.getApplicantId())) {
            throw new BusinessException(403, "回避原则：不能审批自己提交的下线申请");
        }
        if (!StringUtils.hasText(opinion)) {
            throw new BusinessException("驳回必须填写审批意见");
        }

        CmsOfflineApply patch = new CmsOfflineApply();
        patch.setApplyId(applyId);
        patch.setStatus(2);
        patch.setApproverId(approverId);
        patch.setApproveOpinion(opinion);
        patch.setApproveTime(LocalDateTime.now());
        offlineApplyMapper.updateById(patch);
    }

    // ------------------------------------------------------------------
    // 内部工具
    // ------------------------------------------------------------------

    private Long currentUserId() {
        Long id = UserContext.getUserId();
        if (id == null) {
            throw new BusinessException(401, "登录状态已失效");
        }
        return id;
    }

    private CmsAuditTask loadPendingTask(Long taskId) {
        if (taskId == null) {
            throw new BusinessException("任务ID不能为空");
        }
        CmsAuditTask task = taskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException("审批任务不存在");
        }
        if (task.getStatus() == null || task.getStatus() != TASK_PENDING) {
            throw new BusinessException("该任务已处理或已作废，请刷新后重试");
        }
        return task;
    }

    private CmsOfflineApply loadPendingApply(Long applyId) {
        CmsOfflineApply apply = offlineApplyMapper.selectById(applyId);
        if (apply == null) {
            throw new BusinessException("下线申请不存在");
        }
        if (apply.getStatus() == null || apply.getStatus() != 0) {
            throw new BusinessException("该申请已处理，请刷新后重试");
        }
        return apply;
    }

    private CmsArticle loadArticle(Long articleId) {
        CmsArticle article = articleMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException("文章不存在或已删除");
        }
        return article;
    }

    /**
     * 回避原则：提交人不得审批本人内容。
     */
    private void checkAvoidance(CmsArticle article, Long auditorId) {
        if (auditorId.equals(article.getAuthorId())) {
            throw new BusinessException(403, "回避原则：不能审批自己提交的文章");
        }
    }

    /**
     * 任务归属校验：当前用户必须拥有任务要求的角色。
     * 防止 EDITOR 直接调用 CHIEF 的终审任务ID。
     */
    private void checkTaskRole(CmsAuditTask task, Long userId) {
        List<String> roles = userMapper.selectRoleCodesByUserId(userId);
        // 超级管理员可以处理任意节点的待办：待办列表对他不按角色过滤，
        // 这里也必须同步放开，否则会出现"看得见、点通过却 403"的矛盾
        if (roles != null && roles.contains("ADMIN")) {
            return;
        }
        if (roles == null || !roles.contains(task.getAssigneeRole())) {
            throw new BusinessException(403, "当前账号没有处理该审批节点的权限");
        }
    }

    private void writeRecord(CmsAuditTask task, CmsArticle article, Long auditorId,
                            int result, String opinion) {
        long cost = 0L;
        if (task.getCreateTime() != null) {
            cost = Duration.between(task.getCreateTime(), LocalDateTime.now()).toMillis();
        }
        CmsAuditRecord record = new CmsAuditRecord();
        record.setTaskId(task.getTaskId());
        record.setArticleId(article.getArticleId());
        record.setAuditorId(auditorId);
        record.setResult(result);
        record.setOpinion(opinion);
        record.setCostTime(Math.max(cost, 0L));
        recordMapper.insert(record);
    }

    private void changeStatus(CmsArticle article, int toStatus, String remark, Long operatorId) {
        CmsArticle patch = new CmsArticle();
        patch.setArticleId(article.getArticleId());
        patch.setStatus(toStatus);
        articleMapper.updateById(patch);
        writeFlow(article.getArticleId(), article.getStatus(), toStatus, operatorId, remark);
    }

    private void writeFlow(Long articleId, Integer fromStatus, Integer toStatus,
                           Long operatorId, String remark) {
        CmsArticleFlow flow = new CmsArticleFlow();
        flow.setArticleId(articleId);
        flow.setFromStatus(fromStatus);
        flow.setToStatus(toStatus);
        flow.setOperatorId(operatorId);
        flow.setOperatorName(UserContext.getUsername());
        flow.setRemark(remark);
        flowMapper.insert(flow);
    }
}
