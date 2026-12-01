package com.campus.cms.service;

import com.campus.cms.common.PageResult;
import com.campus.cms.entity.SysUser;

import java.util.List;
import java.util.Map;

/**
 * 用户与登录服务（公共模块）。
 */
public interface UserService {

    /**
     * 登录校验。
     *
     * @return 校验通过的用户（密码字段已置空）
     * @throws com.campus.cms.exception.BusinessException 账号不存在 / 密码错误 / 账号被禁用
     */
    SysUser login(String username, String password);

    /**
     * 注册，默认分配 USER 角色。
     */
    void register(String username, String password, String realName, String email);

    /**
     * 当前登录用户信息（账号、姓名、角色、权限码）。
     */
    Map<String, Object> currentInfo(Long userId);

    /**
     * 用户分页查询。
     */
    PageResult<SysUser> page(int page, int size, String keyword);

    /**
     * 给用户分配角色（先清空原有角色，再写入新角色）。
     */
    void assignRole(Long userId, Long roleId);

    /**
     * 查用户的权限编码集合，供前端控制按钮显示。
     */
    List<String> permCodes(Long userId);

    /**
     * 查用户的角色编码集合。
     */
    List<String> roleCodes(Long userId);
}
