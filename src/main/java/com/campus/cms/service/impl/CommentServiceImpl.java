package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.cms.common.ArticleStatus;
import com.campus.cms.common.PageResult;
import com.campus.cms.context.UserContext;
import com.campus.cms.entity.CmsArticle;
import com.campus.cms.entity.CmsComment;
import com.campus.cms.entity.CmsCommentReport;
import com.campus.cms.entity.CmsSensitiveWord;
import com.campus.cms.exception.BusinessException;
import com.campus.cms.mapper.CmsArticleMapper;
import com.campus.cms.mapper.CmsCommentMapper;
import com.campus.cms.mapper.CmsCommentReportMapper;
import com.campus.cms.mapper.CmsSensitiveWordMapper;
import com.campus.cms.service.CommentService;
import com.campus.cms.util.SensitiveWordFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 评论互动服务实现（甲·M2）
 *
 * <p>举报处置是「审批类」流程的又一个实例，骨架与内容审批完全一致：
 * 单据化 → 换人处理 → 回避约束 → 事务 + 留痕。
 */
@Service
public class CommentServiceImpl implements CommentService {

    private static final int MAX_CONTENT_LENGTH = 1000;
    private static final int STATUS_NORMAL = 1;
    private static final int STATUS_SHIELDED = 2;

    /** 举报单状态 */
    private static final int REPORT_PENDING = 0;
    private static final int REPORT_DONE = 1;
    private static final int REPORT_REJECTED = 2;

    /** 处置结果 */
    private static final int RESULT_IGNORE = 1;
    private static final int RESULT_SHIELD = 2;
    private static final int RESULT_DELETE = 3;

    @Autowired
    private CmsCommentMapper commentMapper;

    @Autowired
    private CmsCommentReportMapper reportMapper;

    @Autowired
    private CmsArticleMapper articleMapper;

    @Autowired
    private CmsSensitiveWordMapper sensitiveWordMapper;

    @Autowired
    private SensitiveWordFilter sensitiveWordFilter;

    @Override
    public PageResult<CmsComment> byArticle(Long articleId, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;

        List<CmsComment> records = commentMapper.selectByArticle(articleId, offset, safeSize);
        long total = commentMapper.countByArticle(articleId);
        long pages = (total + safeSize - 1) / safeSize;
        return new PageResult<>(records, total, safePage, safeSize, pages);
    }

    @Override
    public PageResult<CmsComment> adminPage(int page, int size, Integer status, String keyword) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;

        List<CmsComment> records = commentMapper.selectAdminList(status, keyword, offset, safeSize);
        long total = commentMapper.countAdminList(status, keyword);
        long pages = (total + safeSize - 1) / safeSize;
        return new PageResult<>(records, total, safePage, safeSize, pages);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long publish(Long articleId, String content, Long parentId) {
        if (articleId == null) {
            throw new BusinessException("文章ID不能为空");
        }
        if (!StringUtils.hasText(content)) {
            throw new BusinessException("评论内容不能为空");
        }
        String text = content.trim();
        if (text.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException("评论不能超过 " + MAX_CONTENT_LENGTH + " 个字");
        }

        CmsArticle article = articleMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException("文章不存在");
        }
        if (article.getStatus() == null || article.getStatus() != ArticleStatus.PUBLISHED) {
            throw new BusinessException("只有已发布的文章才能评论");
        }

        // 级别 2：直接拦截，不给出任何发布机会
        String blocked = sensitiveWordFilter.firstBlockedWord(text);
        if (blocked != null) {
            throw new BusinessException("评论包含违禁词「" + blocked + "」，请修改后再提交");
        }
        // 级别 1：替换成 *** 后正常入库
        String filtered = sensitiveWordFilter.filter(text);

        if (parentId != null) {
            CmsComment parent = commentMapper.selectById(parentId);
            if (parent == null || !articleId.equals(parent.getArticleId())) {
                throw new BusinessException("回复的评论不存在或不属于该文章");
            }
        }

        CmsComment comment = new CmsComment();
        comment.setArticleId(articleId);
        comment.setUserId(currentUserId());
        comment.setParentId(parentId);
        comment.setContent(filtered);
        comment.setStatus(STATUS_NORMAL);
        comment.setLikeCount(0);
        commentMapper.insert(comment);
        return comment.getCommentId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long commentId) {
        CmsComment comment = requireComment(commentId);
        // 只能删自己的评论；管理员走管理端接口（由权限注解保证）
        if (!currentUserId().equals(comment.getUserId())) {
            throw new BusinessException(403, "只能删除自己发表的评论");
        }
        commentMapper.deleteById(commentId);
    }

    @Override
    public void shield(Long commentId) {
        requireComment(commentId);
        CmsComment patch = new CmsComment();
        patch.setCommentId(commentId);
        patch.setStatus(STATUS_SHIELDED);
        commentMapper.updateById(patch);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long report(Long commentId, String reason) {
        if (!StringUtils.hasText(reason)) {
            throw new BusinessException("请填写举报理由");
        }
        CmsComment comment = requireComment(commentId);
        Long reporterId = currentUserId();

        // 不能举报自己的评论
        if (reporterId.equals(comment.getUserId())) {
            throw new BusinessException("不能举报自己的评论");
        }
        // 一条评论同一用户只能举报一次（数据库唯一索引兜底并发）
        Long exists = reportMapper.selectCount(new LambdaQueryWrapper<CmsCommentReport>()
                .eq(CmsCommentReport::getCommentId, commentId)
                .eq(CmsCommentReport::getReporterId, reporterId));
        if (exists != null && exists > 0) {
            throw new BusinessException("你已经举报过这条评论，请等待处理");
        }

        CmsCommentReport report = new CmsCommentReport();
        report.setCommentId(commentId);
        report.setReporterId(reporterId);
        report.setReason(reason.trim());
        report.setStatus(REPORT_PENDING);
        reportMapper.insert(report);
        return report.getReportId();
    }

    @Override
    public PageResult<CmsCommentReport> reportPage(int page, int size, Integer status) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;

        List<CmsCommentReport> records = reportMapper.selectReportList(status, offset, safeSize);
        long total = reportMapper.countReportList(status);
        long pages = (total + safeSize - 1) / safeSize;
        return new PageResult<>(records, total, safePage, safeSize, pages);
    }

    /**
     * 处置举报单。
     *
     * <p>两条回避约束：
     * <ol>
     *   <li>举报人不能处置自己提交的举报</li>
     *   <li>被举报评论的作者也不能处置针对自己的举报（利益相关）</li>
     * </ol>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleReport(Long reportId, Integer handleResult, String remark) {
        if (handleResult == null
                || (handleResult != RESULT_IGNORE
                && handleResult != RESULT_SHIELD
                && handleResult != RESULT_DELETE)) {
            throw new BusinessException("处置结果不合法");
        }

        CmsCommentReport report = reportMapper.selectById(reportId);
        if (report == null) {
            throw new BusinessException("举报单不存在");
        }
        if (report.getStatus() == null || report.getStatus() != REPORT_PENDING) {
            throw new BusinessException("该举报单已处理，请刷新后重试");
        }

        Long handlerId = currentUserId();
        if (handlerId.equals(report.getReporterId())) {
            throw new BusinessException(403, "回避原则：不能处置自己提交的举报");
        }

        CmsComment comment = commentMapper.selectById(report.getCommentId());
        if (comment != null && handlerId.equals(comment.getUserId())) {
            throw new BusinessException(403, "回避原则：不能处置针对自己评论的举报");
        }

        // ① 更新举报单
        CmsCommentReport patch = new CmsCommentReport();
        patch.setReportId(reportId);
        patch.setStatus(handleResult == RESULT_IGNORE ? REPORT_REJECTED : REPORT_DONE);
        patch.setHandleResult(handleResult);
        patch.setHandlerId(handlerId);
        patch.setHandleRemark(remark);
        patch.setHandleTime(LocalDateTime.now());
        reportMapper.updateById(patch);

        // ② 按处置结果处理评论
        if (comment != null && handleResult == RESULT_SHIELD) {
            CmsComment shield = new CmsComment();
            shield.setCommentId(comment.getCommentId());
            shield.setStatus(STATUS_SHIELDED);
            commentMapper.updateById(shield);
        } else if (comment != null && handleResult == RESULT_DELETE) {
            commentMapper.deleteById(comment.getCommentId());
        }
    }

    // ------------------------------------------------------------------
    // 敏感词库
    // ------------------------------------------------------------------

    @Override
    public List<CmsSensitiveWord> listWords() {
        return sensitiveWordMapper.selectList(new LambdaQueryWrapper<CmsSensitiveWord>()
                .orderByAsc(CmsSensitiveWord::getLevel)
                .orderByAsc(CmsSensitiveWord::getWordId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addWord(String word, Integer level) {
        if (!StringUtils.hasText(word)) {
            throw new BusinessException("敏感词不能为空");
        }
        String text = word.trim();
        Long exists = sensitiveWordMapper.selectCount(new LambdaQueryWrapper<CmsSensitiveWord>()
                .eq(CmsSensitiveWord::getWord, text));
        if (exists != null && exists > 0) {
            throw new BusinessException("该敏感词已存在");
        }
        CmsSensitiveWord entity = new CmsSensitiveWord();
        entity.setWord(text);
        entity.setLevel(level == null ? SensitiveWordFilter.LEVEL_MASK : level);
        entity.setStatus(1);
        sensitiveWordMapper.insert(entity);

        // 词库变了，重建 Trie 树
        sensitiveWordFilter.refresh();
        return entity.getWordId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteWord(Long wordId) {
        sensitiveWordMapper.deleteById(wordId);
        sensitiveWordFilter.refresh();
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

    private CmsComment requireComment(Long commentId) {
        CmsComment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException("评论不存在或已删除");
        }
        return comment;
    }
}
