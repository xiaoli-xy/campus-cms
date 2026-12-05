package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsArticle;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.Map;

/** 文章表数据访问（甲 · M1）。编译骨架，聚合 SQL 由甲补充到 XML。 */
@Mapper
public interface CmsArticleMapper extends BaseMapper<CmsArticle> {

    /** 按状态分组统计文章数（看板用） */
    List<Map<String, Object>> countGroupByStatus();

    /** 按栏目分组统计文章数（看板分布用） */
    List<Map<String, Object>> countGroupByCategory();
}
