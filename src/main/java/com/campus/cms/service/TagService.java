package com.campus.cms.service;

import com.campus.cms.entity.CmsTag;
import java.util.List;

public interface TagService {

    /**
     * 新增标签
     */
    int addTag(CmsTag tag);

    /**
     * 删除标签
     */
    int deleteTag(Integer tagId);

    /**
     * 根据id查询标签
     */
    CmsTag getById(Integer tagId);

    /**
     * 查询全部标签
     */
    List<CmsTag> listAll();

    /**
     * 给文章绑定标签（自动维护引用计数）
     */
    void bindArticleTag(Integer articleId, Integer tagId);

    /**
     * 解除文章标签关联（自动维护引用计数）
     */
    void unbindArticleTag(Integer articleId, Integer tagId);

    /**
     * 获取文章绑定的所有标签
     */
    List<CmsTag> getTagsByArticleId(Integer articleId);
}
