package com.campus.cms.interceptor;

import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * 登录拦截器。
 *
 * <p>未登录时按请求类型区分处理：/api/** 返回 401 的 JSON，页面请求 302 跳登录页。
 * 这样前端能统一按 code 判断，也不会把 JSON 返回给浏览器地址栏。
 */
public class LoginInterceptor implements HandlerInterceptor {

    /** session 中存放当前登录用户的键 */
    public static final String SESSION_USER = "loginUser";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {

        // 跨域预检请求直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        HttpSession session = request.getSession(false);
        Object user = session == null ? null : session.getAttribute(SESSION_USER);
        if (user != null) {
            return true;
        }

        String uri = request.getRequestURI();
        // 接口请求：返回 JSON，让前端统一处理
        if (uri != null && uri.contains("/api/")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"未登录或登录已过期\",\"data\":null}");
            return false;
        }

        // 页面请求：重定向到登录页
        response.sendRedirect(request.getContextPath() + "/login");
        return false;
    }
}
