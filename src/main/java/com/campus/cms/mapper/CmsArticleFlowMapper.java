package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsArticleFlow;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文章状态流转轨迹表数据访问
 *
 * <p>通用 CRUD 由 MyBatis-Plus 的 {@link BaseMapper} 提供；
 * 多表关联、聚合统计等复杂 SQL 写在 resources/mapper/CmsArticleFlowMapper.xml 中。
 */
@Mapper
public interface CmsArticleFlowMapper extends BaseMapper<CmsArticleFlow> {
}
