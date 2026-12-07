package com.campus.cms.config;

import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.CharacterEncodingFilter;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.support.AbstractAnnotationConfigDispatcherServletInitializer;

import javax.servlet.Filter;
import javax.servlet.MultipartConfigElement;
import javax.servlet.ServletRegistration;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Web 应用初始化，代替 web.xml。
 *
 * <p>继承 AbstractAnnotationConfigDispatcherServletInitializer，
 * 由容器启动时回调：注册 DispatcherServlet 的映射、根容器与子容器的配置类、
 * 编码过滤器与 ContextLoaderListener。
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
     * 统一 UTF-8，避免请求参数与响应中文乱码。
     */
    @Override
    protected Filter[] getServletFilters() {
        return new Filter[]{new CharacterEncodingFilter("UTF-8", true)};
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
