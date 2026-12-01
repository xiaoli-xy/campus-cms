package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsArticleTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 文章-标签关联表数据访问（丙 · M6）。
 */
@Mapper
public interface CmsArticleTagMapper extends BaseMapper<CmsArticleTag> {

    /** 查某篇文章已绑定的标签ID集合 */
    List<Long> selectTagIdsByArticle(@Param("articleId") Long articleId);

    /** 解绑某篇文章的指定标签 */
    int deleteByArticleAndTag(@Param("articleId") Long articleId,
                              @Param("tagId") Long tagId);
}
