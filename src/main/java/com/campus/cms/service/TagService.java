package com.campus.cms.service;

import com.campus.cms.common.PageResult;
import com.campus.cms.entity.CmsTag;

import java.util.List;
import java.util.Map;

/**
 * 标签与内容检索服务（丙 · M6）。
 *
 * <p>覆盖：标签 CRUD、文章打标 / 解绑、按标签聚合检索、关键词全文检索、标签云权重。
 */
public interface TagService {

    /** 标签分页列表 */
    PageResult<CmsTag> page(int page, int size, String keyword);

    /** 全部启用标签（下拉 / 多选框用） */
    List<CmsTag> listAll();

    /** 标签云：按引用次数降序，附权重等级 */
    List<Map<String, Object>> cloud();

    /** 新建标签（重名校验） */
    void create(String tagName, String tagColor);

    /** 修改标签名 / 颜色 */
    void update(Long tagId, String tagName, String tagColor);

    /** 停用 / 启用标签 */
    void toggleStatus(Long tagId);

    /** 删除标签（解绑关联后删除） */
    void delete(Long tagId);

    /** 给文章批量打标：先解绑传入集合之外的旧标签，再补齐本次标签 */
    void bindArticleTags(Long articleId, List<Long> tagIds);

    /** 解绑文章与某标签 */
    void unbind(Long articleId, Long tagId);

    /**
     * 综合检索：关键词 + 标签 + 栏目组合，只返回已发布文章。
     *
     * @param keyword 标题 / 摘要 / 正文关键词
     * @param tagId   标签ID，可空
     * @param categoryId 栏目ID，可空
     */
    PageResult<Map<String, Object>> search(int page, int size, String keyword,
                                           Long tagId, Long categoryId);

    /** 查某篇文章已绑定的标签ID集合 */
    List<Long> tagIdsOfArticle(Long articleId);
}
