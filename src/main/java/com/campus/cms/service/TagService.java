package com.campus.cms.service;

import com.campus.cms.entity.CmsTag;
import java.util.List;

public interface TagService {
    void addTag(CmsTag tag);
    void deleteTag(Long tagId);
    List<CmsTag> listAll();

    /** 标签云：按引用次数降序（search 页面用） */
    List<CmsTag> cloud();
    void bindArticleTag(Long articleId, Long tagId);
    void unbindArticleTag(Long articleId, Long tagId);
    List<CmsTag> getTagsByArticleId(Long articleId);
}
