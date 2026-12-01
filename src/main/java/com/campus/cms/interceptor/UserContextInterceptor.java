package com.campus.cms.interceptor;

import com.campus.cms.context.UserContext;
import com.campus.cms.entity.SysUser;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * 用户上下文拦截器（公共模块）。
 *
 * <p>职责单一：只做「session 用户 → ThreadLocal」的搬运与清理，不做登录校验
 * （登录校验是 {@link LoginInterceptor} 的事）。
 *
 * <p>顺序上必须排在 {@link LoginInterceptor} 之前：
 * 先填充上下文，后面的权限切面、日志切面才拿得到当前用户。
 *
 * <p>{@code afterCompletion} 的清理是必须的：Tomcat 线程池会复用线程，
 * 不清理会导致下一个请求读到上一个用户的信息。
 */
public class UserContextInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            Object user = session.getAttribute(LoginInterceptor.SESSION_USER);
            if (user instanceof SysUser) {
                UserContext.set((SysUser) user);
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }
}
