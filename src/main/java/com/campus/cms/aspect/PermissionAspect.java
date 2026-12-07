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
 * 接口权限切面。
 *
 * <p>拦截所有标注 @RequirePermission 的方法，按“用户 → 角色 → 权限码”查库判断。
 * 权限码没有写死在切面里，给角色增删权限只改数据、不改代码。
 * <p>注解的 value 是数组，拥有其中任意一个权限码即可通过。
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

        // 权限码按“用户 → 角色 → 权限”查库，不把角色写死在代码里
        List<String> perms = userMapper.selectPermCodesByUserId(user.getUserId());

        // 注解支持写多个权限码：拥有其中任意一个即可通过
        boolean allowed = false;
        // 注解支持多个权限码，命中任意一个即通过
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
