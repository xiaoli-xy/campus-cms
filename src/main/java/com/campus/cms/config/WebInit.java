package com.campus.cms.config;

import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.CharacterEncodingFilter;
import org.springframework.web.filter.FormContentFilter;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.support.AbstractAnnotationConfigDispatcherServletInitializer;

import javax.servlet.Filter;
import javax.servlet.MultipartConfigElement;
import javax.servlet.ServletRegistration;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Web 应用启动入口：Servlet 3.0 注解方式，等价于 web.xml。
 *
 * <p>Tomcat 9 启动时自动发现本类，按顺序执行：
 * <ol>
 *   <li>用 {@link SpringConfig} 建根容器（数据源 / MyBatis / 事务 / Service）</li>
 *   <li>用 {@link SpringMvcConfig} 建 MVC 子容器（Controller / JSON / 拦截器）</li>
 *   <li>把 DispatcherServlet 映射到 "/"</li>
 *   <li>挂 UTF-8 编码过滤器</li>
 *   <li>设置文件上传大小上限</li>
 * </ol>
 *
 * <p>整个工程刻意不引入 Spring Boot，所以没有 {@code main} 方法，
 * 必须部署到 Tomcat 9 运行（见 README）。
 */
public class WebInit extends AbstractAnnotationConfigDispatcherServletInitializer {

    /** 配置文件读不到时的兜底值：单文件 10MB */
    private static final long DEFAULT_MAX_FILE_SIZE = 10L * 1024 * 1024;
    /** 配置文件读不到时的兜底值：单次请求 30MB */
    private static final long DEFAULT_MAX_REQUEST_SIZE = 30L * 1024 * 1024;

    @Override
    protected Class<?>[] getRootConfigClasses() {
        return new Class<?>[]{SpringConfig.class};
    }

    @Override
    protected Class<?>[] getServletConfigClasses() {
        return new Class<?>[]{SpringMvcConfig.class};
    }

    /**
     * "/" 表示 DispatcherServlet 接管所有请求。
     * JSP 仍由 Tomcat 的 JSP Servlet 处理，不会被截走。
     */
    @Override
    protected String[] getServletMappings() {
        return new String[]{"/"};
    }

    /**
     * 找不到 handler 时抛异常而不是直接返回容器 404，
     * 这样全局异常处理才能输出统一的 JSON 结构。
     */
    @Override
    protected DispatcherServlet createDispatcherServlet(WebApplicationContext servletAppContext) {
        DispatcherServlet servlet = (DispatcherServlet) super.createDispatcherServlet(servletAppContext);
        servlet.setThrowExceptionIfNoHandlerFound(true);
        return servlet;
    }

    /**
     * 统一 UTF-8，避免请求参数与响应中文乱码；
     * 再加 FormContentFilter，让 PUT/PATCH/DELETE 的表单体也能被 @RequestParam 读到
     * （Servlet 规范默认只对 POST 解析表单参数）。
     */
    @Override
    protected Filter[] getServletFilters() {
        return new Filter[]{
                new CharacterEncodingFilter("UTF-8", true),
                new FormContentFilter()
        };
    }

    /**
     * 上传大小限制（容器层）。
     * 数值来自 jdbc.properties；业务层 UploadUtils 还会再校验一次，
     * 形成「容器拦一层 + 业务拦一层」的双保险。
     */
    @Override
    protected void customizeRegistration(ServletRegistration.Dynamic registration) {
        Properties config = loadConfig();

        long maxFileSize = parseLong(config.getProperty("file.max-file-size"), DEFAULT_MAX_FILE_SIZE);
        long maxRequestSize = parseLong(config.getProperty("file.max-request-size"), DEFAULT_MAX_REQUEST_SIZE);

        // 请求总上限不能小于单文件上限，否则一个合法文件都传不进来
        if (maxRequestSize < maxFileSize) {
            maxRequestSize = maxFileSize;
        }

        registration.setMultipartConfig(new MultipartConfigElement("", maxFileSize, maxRequestSize, 0));
    }

    private Properties loadConfig() {
        Properties properties = new Properties();
        try (InputStream in = Thread.currentThread().getContextClassLoader()
                .getResourceAsStream("jdbc.properties")) {
            if (in != null) {
                properties.load(in);
            }
        } catch (IOException e) {
            // 读不到就用兜底值，不影响启动
        }
        return properties;
    }

    private long parseLong(String value, long defaultValue) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
