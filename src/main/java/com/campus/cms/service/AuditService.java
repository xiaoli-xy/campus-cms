package com.campus.cms.service;

import com.campus.cms.common.PageResult;
import com.campus.cms.entity.CmsArticleFlow;
import com.campus.cms.entity.CmsAuditRecord;
import com.campus.cms.entity.CmsAuditTask;
import com.campus.cms.entity.CmsOfflineApply;

import java.util.List;

/**
 * 审核与发布流转服务（乙·M3）
 *
 * <p>核心是「两级审批 + 回避原则」：
 * 作者提交 → 栏目编辑初审 → 总编终审 → 发布。
 * 任何一级的审批人都不能是该文章的作者（四眼原则）。
 */
public interface AuditService {

    /**
     * 文章提交审核时生成一级（EDITOR）待办任务。
     *
     * <p>由 {@code ArticleService#submit} 在同一事务内调用。
     */
    void createFirstTask(Long articleId, String authorName);

    /** 我的待办列表（按角色匹配 + 排除自己写的） */
    List<CmsAuditTask> myTasks(Long userId);

    /** 我的待办数量 */
    long myTaskCount(Long userId);

    /**
     * 审批通过。
     *
     * <p>五步原子操作：关闭当前任务 → 写审批记录 → 改文章状态 → 生成下一级任务（或发布）→ 写状态轨迹。
     */
    void approve(Long taskId, String opinion);

    /** 审批驳回：任务关闭、文章置为已驳回、其它待办作废 */
    void reject(Long taskId, String opinion);

    /** 某篇文章的审批记录 */
    List<CmsAuditRecord> records(Long articleId);

    /** 某篇文章的状态流转轨迹 */
    List<CmsArticleFlow> flows(Long articleId);

    /** 下线申请分页 */
    PageResult<CmsOfflineApply> offlinePage(int page, int size, Integer status);

    /** 提交下线申请（仅已发布文章可申请） */
    Long applyOffline(Long articleId, String reason);

    /** 下线申请通过：文章置为已下线 */
    void approveOffline(Long applyId, String opinion);

    /** 下线申请驳回 */
    void rejectOffline(Long applyId, String opinion);
}
