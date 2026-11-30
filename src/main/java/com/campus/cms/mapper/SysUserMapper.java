package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户表数据访问。
 *
 * <p>通用 CRUD 由 MyBatis-Plus 的 {@link BaseMapper} 提供；
 * 多表关联的权限查询写在 resources/mapper/SysUserMapper.xml 中。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 按账号查用户（登录用）。
     *
     * @return 查不到返回 null
     */
    SysUser selectByUsername(@Param("username") String username);

    /**
     * 查用户拥有的全部角色编码。
     *
     * <p>用户 → sys_user_role → sys_role，一条 SQL 取回。
     */
    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);

    /**
     * 查用户拥有的全部权限编码（去重）。
     *
     * <p>用户 → sys_user_role → sys_role_permission → sys_permission，三表连接。
     * 权限切面就是靠这个查询做到「不硬编码角色」的。
     */
    List<String> selectPermCodesByUserId(@Param("userId") Long userId);
}
