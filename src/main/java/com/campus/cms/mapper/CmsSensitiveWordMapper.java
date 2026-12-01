package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsSensitiveWord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 敏感词表数据访问
 *
 * <p>通用 CRUD 由 MyBatis-Plus 的 {@link BaseMapper} 提供；
 * 多表关联、聚合统计等复杂 SQL 写在 resources/mapper/CmsSensitiveWordMapper.xml 中。
 */
@Mapper
public interface CmsSensitiveWordMapper extends BaseMapper<CmsSensitiveWord> {
}
