package com.campus.cms.interceptor;

import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * 登录拦截器（公共模块）。
 *
 * <p>拦截两类请求，处理方式不同：
 * <ul>
 *   <li><b>接口</b>（{@code /api/**}）：返回 401 + 统一 JSON 结构，
 *       因为 Ajax 无法跟随 302 重定向，前端 common.js 收到 401 后自己跳登录页</li>
 *   <li><b>页面</b>（{@code /index}、{@code /category} 等）：302 重定向到登录页，
 *       这是浏览器地址栏访问，跟随重定向才符合预期</li>
 * </ul>
 *
 * <p>放行清单（登录页、登录/注册接口、静态资源）在
 * {@code SpringMvcConfig#addInterceptors} 里配置。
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
