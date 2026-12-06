package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsArticleTag;
import com.campus.cms.entity.CmsTag;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface CmsArticleTagMapper extends BaseMapper<CmsArticleTag> {

    /**
     * 根据文章id查询对应的标签集合（关联查询）
     * @param articleId 文章id
     * @return 标签列表
     */
    List<CmsTag> selectTagsByArticleId(Long articleId);

}
