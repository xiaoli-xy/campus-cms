package com.campus.cms.context;

import com.campus.cms.entity.SysUser;

/**
 * 当前登录用户的线程上下文。
 *
 * <p>登录拦截器把用户放进 ThreadLocal，业务层通过 getUserId() 直接取，
 * 不必在方法参数里层层传递。请求结束由拦截器负责清理，避免线程复用时数据串台。
 */
public final class UserContext {

    private static final ThreadLocal<SysUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(SysUser user) {
        HOLDER.set(user);
    }

    /** 可能返回 null（未登录） */
    public static SysUser get() {
        return HOLDER.get();
    }

    /** 取当前用户ID，未登录返回 null */
    public static Long getUserId() {
        SysUser user = HOLDER.get();
        return user == null ? null : user.getUserId();
    }

    /** 取当前用户账号，未登录返回 null */
    public static String getUsername() {
        SysUser user = HOLDER.get();
        return user == null ? null : user.getUsername();
    }

    /** 必须调用，否则线程复用会串号 */
    public static void clear() {
        HOLDER.remove();
    }
}
