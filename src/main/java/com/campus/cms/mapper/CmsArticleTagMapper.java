package com.campus.cms.mapper;

import com.campus.cms.entity.CmsArticleTag;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface CmsArticleTagMapper {

    int insert(CmsArticleTag articleTag);

    int deleteByArticleAndTag(@Param("articleId") Integer articleId, @Param("tagId") Integer tagId);

    List<CmsArticleTag> selectByArticleId(Integer articleId);

    List<CmsArticleTag> selectByTagId(Integer tagId);

    /**
     * 删除文章全部标签关联
     */
    int deleteByArticleId(Integer articleId);
}
