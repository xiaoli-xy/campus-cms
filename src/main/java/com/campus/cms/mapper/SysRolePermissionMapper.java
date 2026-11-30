package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.SysRolePermission;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色-权限关联表数据访问。
 *
 * <p>通用 CRUD 由 MyBatis-Plus 的 {@link BaseMapper} 提供；
 * 多表关联、聚合统计等复杂 SQL 写在 resources/mapper/SysRolePermissionMapper.xml 中。
 */
@Mapper
public interface SysRolePermissionMapper extends BaseMapper<SysRolePermission> {
}
