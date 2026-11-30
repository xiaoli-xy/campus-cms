package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.SysOperationLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 操作日志表数据访问。
 *
 * <p>通用 CRUD 由 MyBatis-Plus 的 {@link BaseMapper} 提供；
 * 多表关联、聚合统计等复杂 SQL 写在 resources/mapper/SysOperationLogMapper.xml 中。
 */
@Mapper
public interface SysOperationLogMapper extends BaseMapper<SysOperationLog> {
}
