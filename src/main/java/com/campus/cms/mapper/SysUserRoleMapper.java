package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.SysUserRole;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户-角色关联表数据访问。
 *
 * <p>通用 CRUD 由 MyBatis-Plus 的 {@link BaseMapper} 提供；
 * 多表关联、聚合统计等复杂 SQL 写在 resources/mapper/SysUserRoleMapper.xml 中。
 */
@Mapper
public interface SysUserRoleMapper extends BaseMapper<SysUserRole> {
}
