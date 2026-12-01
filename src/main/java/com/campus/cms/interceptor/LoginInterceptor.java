package com.campus.cms.interceptor;

import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * 登录拦截器（公共模块）。
 *
 * <p>只拦 {@code /api/**}，登录页、静态资源、登录/注册接口由
 * {@code SpringMvcConfig#addInterceptors} 的放行清单排除。
 *
 * <p>未登录时返回 401 + 统一 JSON 结构，前端 common.js 收到 401 后跳登录页。
 * 这里直接写 JSON 而不是重定向，是因为接口调用（Ajax）无法跟随 302。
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

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":401,\"message\":\"未登录或登录已过期\",\"data\":null}");
        return false;
    }
}
