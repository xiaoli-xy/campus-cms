package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.cms.common.PageResult;
import com.campus.cms.entity.SysUser;
import com.campus.cms.entity.SysUserRole;
import com.campus.cms.exception.BusinessException;
import com.campus.cms.mapper.SysUserMapper;
import com.campus.cms.mapper.SysUserRoleMapper;
import com.campus.cms.service.UserService;
import com.campus.cms.util.PasswordUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 用户与权限服务实现。
 *
 * <p>三件事：注册时加盐哈希密码；登录时校验并返回用户；按用户查权限码集合。
 * 权限码集合同时被权限切面和页面菜单使用，保证两者判断一致。
 */
@Service
public class UserServiceImpl implements UserService {

    /** 用户列表只暴露这些字段，密码与盐一律不回传 */
    private static final Pattern EMAIL = Pattern.compile("^[\\w.-]+@[\\w-]+(\\.[\\w-]+)+$");

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private SysUserRoleMapper userRoleMapper;
    /**
     * 登录校验。用同一盐重算摘要，MessageDigest.isEqual 做常量时间比较，避免时序攻击。
     */

    @Override
    public SysUser login(String username, String password) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            throw new BusinessException("账号和密码不能为空");
        }

        SysUser user = userMapper.selectByUsername(username.trim());
        // 账号不存在与密码错误给同一个提示，避免枚举出哪些账号存在
        if (user == null) {
            throw new BusinessException(401, "账号或密码错误");
        }
        if (!PasswordUtils.matches(password, user.getSalt(), user.getPassword())) {
            throw new BusinessException(401, "账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(403, "账号已被禁用，请联系管理员");
        }

        // 密码与盐不进 session，也不回传前端
        user.setPassword(null);
        user.setSalt(null);
        return user;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void register(String username, String password, String realName, String email) {
        if (!StringUtils.hasText(username) || username.trim().length() < 3) {
            throw new BusinessException("账号至少 3 个字符");
        }
        if (!StringUtils.hasText(password) || password.length() < 6) {
            throw new BusinessException("密码至少 6 位");
        }
        if (StringUtils.hasText(email) && !EMAIL.matcher(email.trim()).matches()) {
            throw new BusinessException("邮箱格式不正确");
        }

        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username.trim()));
        if (exists != null && exists > 0) {
            throw new BusinessException("账号已被占用");
        }

        // 每个用户生成独立随机盐，避免相同密码产生相同摘要
        String salt = PasswordUtils.generateSalt();

        SysUser user = new SysUser();
        user.setUsername(username.trim());
        user.setSalt(salt);
        user.setPassword(PasswordUtils.encrypt(password, salt));
        user.setRealName(StringUtils.hasText(realName) ? realName.trim() : username.trim());
        user.setEmail(StringUtils.hasText(email) ? email.trim() : null);
        user.setStatus(1);
        userMapper.insert(user);

        // 新用户默认挂 USER 角色（role_id = 4），只读 + 可投稿
        SysUserRole link = new SysUserRole();
        link.setUserId(user.getUserId());
        link.setRoleId(4L);
        userRoleMapper.insert(link);
    }

    @Override
    public Map<String, Object> currentInfo(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(401, "登录状态已失效");
        }
        Map<String, Object> info = new HashMap<>();
        info.put("userId", user.getUserId());
        info.put("username", user.getUsername());
        info.put("realName", user.getRealName());
        info.put("email", user.getEmail());
        info.put("avatar", user.getAvatar());
        info.put("roles", userMapper.selectRoleCodesByUserId(userId));
        info.put("perms", userMapper.selectPermCodesByUserId(userId));
        return info;
    }

    @Override
    public PageResult<SysUser> page(int page, int size, String keyword) {
        Page<SysUser> p = new Page<>(Math.max(page, 1), Math.max(size, 1));
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysUser::getUsername, kw).or().like(SysUser::getRealName, kw));
        }
        wrapper.orderByDesc(SysUser::getUserId);

        Page<SysUser> result = userMapper.selectPage(p, wrapper);
        // 清掉密码与盐，防止随接口泄漏
        result.getRecords().forEach(u -> {
            u.setPassword(null);
            u.setSalt(null);
            u.setRoles(String.join("、", userMapper.selectRoleCodesByUserId(u.getUserId())));
        });
        return new PageResult<>(result.getRecords(), result.getTotal(),
                result.getCurrent(), result.getSize(), result.getPages());
    }
    /**
     * 分配角色。先删除该用户已有的角色关联再插入新的，保持单角色。
     */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignRole(Long userId, Long roleId) {
        if (userId == null || roleId == null) {
            throw new BusinessException("用户与角色不能为空");
        }
        if (userMapper.selectById(userId) == null) {
            throw new BusinessException("用户不存在");
        }
        // 单角色模型：先清空旧角色再写新角色，保证不会同时挂多个角色导致权限膨胀
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));

        SysUserRole link = new SysUserRole();
        link.setUserId(userId);
        link.setRoleId(roleId);
        userRoleMapper.insert(link);
    }
    /**
     * 查询用户的全部权限码，供权限切面与菜单渲染使用。
     */

    @Override
    public List<String> permCodes(Long userId) {
        return userMapper.selectPermCodesByUserId(userId);
    }

    @Override
    public List<String> roleCodes(Long userId) {
        return userMapper.selectRoleCodesByUserId(userId);
    }
}
