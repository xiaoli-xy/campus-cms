package com.campus.cms.interceptor;

import com.campus.cms.context.UserContext;
import com.campus.cms.entity.SysUser;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * 用户上下文拦截器。
 *
 * <p>从 session 取登录用户放进 ThreadLocal，请求结束时清理。
 * 它必须排在登录拦截器之前执行，否则切面里取不到当前用户。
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
