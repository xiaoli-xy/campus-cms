package com.campus.cms.service;

import com.campus.cms.common.PageResult;
import com.campus.cms.entity.CmsComment;
import com.campus.cms.entity.CmsCommentReport;
import com.campus.cms.entity.CmsSensitiveWord;

import java.util.List;

/**
 * 评论互动服务（甲·M2）
 *
 * <p>包含三块：评论发布（敏感词过滤）、评论管理、举报单处置流程。
 */
public interface CommentService {

    /** 某篇文章的评论分页 */
    PageResult<CmsComment> byArticle(Long articleId, int page, int size);

    /** 管理端评论分页（按状态、关键词） */
    PageResult<CmsComment> adminPage(int page, int size, Integer status, String keyword);

    /**
     * 发表评论。
     *
     * <p>拦截级敏感词直接拒绝；替换级敏感词替换成 {@code ***} 后入库。
     *
     * @param parentId 父评论ID，null 表示一级评论
     */
    Long publish(Long articleId, String content, Long parentId);

    /** 删除评论（逻辑删除） */
    void delete(Long commentId);

    /** 屏蔽评论（状态置 2，前台不再展示但数据保留） */
    void shield(Long commentId);

    /** 举报评论 */
    Long report(Long commentId, String reason);

    /** 举报单分页 */
    PageResult<CmsCommentReport> reportPage(int page, int size, Integer status);

    /**
     * 处置举报单。
     *
     * @param handleResult 1忽略 2屏蔽评论 3删除评论
     */
    void handleReport(Long reportId, Integer handleResult, String remark);

    // ---------- 敏感词库 ----------

    List<CmsSensitiveWord> listWords();

    Long addWord(String word, Integer level);

    void deleteWord(Long wordId);
}
