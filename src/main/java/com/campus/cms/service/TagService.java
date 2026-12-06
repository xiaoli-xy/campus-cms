package com.campus.cms.service;

import com.campus.cms.entity.CmsTag;

import java.util.List;

/**
 * 标签与检索服务（丙·M6）。
 */
public interface TagService {

    /** 全部启用标签 */
    List<CmsTag> listAll();

    /** 标签云：按引用次数倒序，前端据此映射字号 */
    List<CmsTag> cloud();

    /** 新增标签 */
    Long create(CmsTag tag);

    /** 修改标签 */
    void update(CmsTag tag);

    /** 删除标签（同时解绑文章） */
    void delete(Long tagId);

    /**
     * 给文章重新绑定标签（先清空后写入）。
     *
     * @param tagIds 为空表示解绑全部
     */
    void bindTags(Long articleId, List<Long> tagIds);

    /** 某篇文章的标签 */
    List<CmsTag> tagsOfArticle(Long articleId);
}
