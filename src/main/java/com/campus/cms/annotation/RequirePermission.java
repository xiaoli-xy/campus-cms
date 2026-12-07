package com.campus.cms.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口权限注解（公共模块）。
 *
 * <p>标在 Controller 方法上，由 {@code PermissionAspect} 拦截校验。
 * 参数是权限编码，与 {@code sys_permission.perm_code} 一一对应，
 * 例如 {@code @RequirePermission("article:audit")}。
 *
 * <p>权限不是硬编码在切面里的：切面会按「用户 → 角色 → 权限」查库，
 * 所以给角色增删权限不需要改代码。
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {

    /**
     * 需要的权限编码，对应 sys_permission.perm_code。
     *
     * <p>支持写多个（满足任意一个即通过），例如
     * {@code @RequirePermission({"tag:manage", "article:add"})}。
     */
    String[] value();

    /** 是否必须登录（默认 true） */
    boolean requireLogin() default true;
}
