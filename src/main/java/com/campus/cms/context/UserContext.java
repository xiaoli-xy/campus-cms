package com.campus.cms.context;

import com.campus.cms.entity.SysUser;

/**
 * 当前登录用户上下文（公共模块）。
 *
 * <p>用 {@link ThreadLocal} 把当前请求的登录用户绑定到执行线程，
 * 这样 Service / Aspect 层不必层层传递 {@code HttpSession} 参数。
 *
 * <p><b>必须成对使用</b>：{@link #set} 之后一定要在请求结束时 {@link #clear}，
 * 否则线程池复用线程会导致上一个请求的用户信息泄漏到下一个请求
 * （即「串号」事故）。清理动作由 {@code UserContextInterceptor#afterCompletion} 负责。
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
