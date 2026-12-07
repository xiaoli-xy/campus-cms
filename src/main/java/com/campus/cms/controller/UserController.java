package com.campus.cms.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.cms.annotation.OperationLog;
import com.campus.cms.annotation.RequirePermission;
import com.campus.cms.common.PageResult;
import com.campus.cms.common.Result;
import com.campus.cms.entity.SysRole;
import com.campus.cms.entity.SysUser;
import com.campus.cms.mapper.SysRoleMapper;
import com.campus.cms.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台用户管理（公共模块）。
 *
 * <p>只有管理员能看用户列表与分配角色，权限由
 * {@code @RequirePermission("user:manage")} 在切面里校验。
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private SysRoleMapper roleMapper;

    /**
     * 用户分页查询，支持按账号或姓名模糊搜索。
     */
    @GetMapping("/page")
    @RequirePermission("user:manage")
    public Result<PageResult<SysUser>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword) {
        return Result.ok(userService.page(page, size, keyword));
    }

    /** 全部角色（分配角色时的下拉数据） */
    @GetMapping("/roles")
    @RequirePermission("user:manage")
    public Result<List<SysRole>> roles() {
        return Result.ok(roleMapper.selectList(
                new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getRoleId)));
    }

    /**
     * 给用户分配角色。
     *
     * <p>用 PUT 且角色ID 走路径，符合 RESTful 语义：
     * {@code PUT /api/users/4/roles/2} 表示"把 4 号用户设为 2 号角色"。
     */
    @PutMapping("/{userId}/roles/{roleId}")
    @RequirePermission("user:assign")
    @OperationLog("分配角色")
    public Result<Void> assignRole(@PathVariable Long userId, @PathVariable Long roleId) {
        userService.assignRole(userId, roleId);
        return Result.ok("角色已更新", null);
    }
}
