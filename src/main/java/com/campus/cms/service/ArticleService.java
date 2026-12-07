package com.campus.cms.service;

import com.campus.cms.common.PageResult;
import com.campus.cms.entity.CmsArticle;
import com.campus.cms.entity.CmsArticleVersion;

import java.util.List;

/**
 * 文章服务（甲·M1 文章内容管理）。
 */
public interface ArticleService {

    /**
     * 多条件分页查询。
     *
     * @param keyword    标题/摘要模糊匹配
     * @param categoryId 栏目过滤
     * @param status     状态过滤
     * @param sortField  排序字段白名单：viewCount / publishTime / title
     * @param includeChildren 为 true 时按栏目「整棵子树」过滤，
     *                        例如点「校园新闻」能看到子栏目里的文章
     */
    PageResult<CmsArticle> page(int page, int size, String keyword,
                                Long categoryId, Integer status,
                                String sortField, boolean asc,
                                boolean includeChildren);

    /**
     * 文章详情（含栏目名、作者名、标签）。
     *
     * @param countView 是否累加浏览量。
     *                  <p>「详情」按钮传 true；编辑页取数传 false，
     *                  否则作者每次改稿都会把自己的文章刷成热门。
     *                  <p>另外只有「已发布」的文章才真正计数——
     *                  草稿、待审核的稿子被审核人反复打开不应算作浏览。
     */
    CmsArticle detail(Long articleId, boolean countView);

    /**
     * 新增文章（草稿），同时写入第 1 版快照。
     *
     * @return 新文章ID
     */
    Long create(CmsArticle article);

    /**
     * 修改文章。
     *
     * <p>用 {@code version} 做乐观锁：客户端必须回传读取时的 version，
     * 若期间被人改过就抛冲突异常，而不是静默覆盖别人的修改。
     */
    void update(CmsArticle article);

    /** 删除（逻辑删除） */
    void delete(Long articleId);

    /** 批量提交审核（草稿 / 已驳回 / 已下线 → 待审核） */
    void batchSubmit(List<Long> articleIds);

    /** 批量下架（仅已发布，需要 article:offline 权限） */
    void batchOffline(List<Long> articleIds);

    /** 批量删除 */
    void batchDelete(List<Long> articleIds);

    /** 历史版本列表（按版本号倒序） */
    List<CmsArticleVersion> versions(Long articleId);

    /** 回滚到指定版本（会生成一个新版本，不删除历史） */
    void rollback(Long articleId, Integer versionNo);

    /**
     * 按标签查已发布文章（标签检索页用）。
     */
    PageResult<CmsArticle> byTag(Long tagId, int page, int size);

    /**
     * 全文检索：标题 / 摘要 / 正文，仅返回已发布文章。
     */
    PageResult<CmsArticle> search(String keyword, int page, int size);
}
