package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsCategory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 栏目表（多级树，cat_path 为物化路径）数据访问。
 *
 * <p>通用 CRUD 由 MyBatis-Plus 的 {@link BaseMapper} 提供；
 * 多表关联、聚合统计等复杂 SQL 写在 resources/mapper/CmsCategoryMapper.xml 中。
 */
@Mapper
public interface CmsCategoryMapper extends BaseMapper<CmsCategory> {
}
