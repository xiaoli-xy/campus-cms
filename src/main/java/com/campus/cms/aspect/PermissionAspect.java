package com.campus.cms.aspect;

import com.campus.cms.annotation.RequirePermission;
import com.campus.cms.context.UserContext;
import com.campus.cms.entity.SysUser;
import com.campus.cms.exception.PermissionDeniedException;
import com.campus.cms.mapper.SysUserMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 接口权限切面（公共模块）。
 *
 * <p>拦截所有标注 {@code @RequirePermission} 的方法，
 * 按「当前用户 → 角色 → 权限」查库判断是否放行。
 *
 * <p><b>刻意不做 ADMIN 硬编码放行</b>：很多项目写
 * {@code if ("ADMIN".equals(roleCode)) return true;}，
 * 结果 {@code sys_permission} 表形同虚设，权限体系退化成"两个写死的角色"。
 * 这里让 ADMIN 的全部权限由数据保证（data.sql 里用
 * {@code INSERT ... SELECT} 一次性授予全部权限），
 * 代码里只认权限码，不认角色名。
 *
 * <p>执行顺序在日志切面之前（Order 更小），
 * 这样被拒绝的请求不会产生一条"成功"的操作日志。
 */
@Aspect
@Component
@Order(1)
public class PermissionAspect {

    private static final Logger log = LoggerFactory.getLogger(PermissionAspect.class);

    @Autowired
    private SysUserMapper userMapper;

    @Pointcut("@annotation(com.campus.cms.annotation.RequirePermission)")
    public void permissionPointcut() {
    }

    @Around("@annotation(requirePermission)")
    public Object check(ProceedingJoinPoint pjp, RequirePermission requirePermission) throws Throwable {
        String[] needs = requirePermission.value();

        SysUser user = UserContext.get();
        if (user == null) {
            if (requirePermission.requireLogin()) {
                throw new PermissionDeniedException("未登录，无法访问该接口");
            }
            return pjp.proceed();
        }

        List<String> perms = userMapper.selectPermCodesByUserId(user.getUserId());

        // 注解支持写多个权限码：拥有其中任意一个即可通过
        boolean allowed = false;
        for (String need : needs) {
            if (perms != null && perms.contains(need)) {
                allowed = true;
                break;
            }
        }
        if (!allowed) {
            log.warn("权限校验失败：user={}, need={}, owned={}",
                    user.getUsername(), String.join("/", needs), perms);
            throw new PermissionDeniedException("权限不足，需要「" + String.join(" 或 ", needs) + "」权限");
        }

        return pjp.proceed();
    }
}
