package com.campus.cms.config;

import com.campus.cms.interceptor.LoginInterceptor;
import com.campus.cms.interceptor.UserContextInterceptor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.multipart.support.StandardServletMultipartResolver;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * MVC 子容器配置：Controller、JSON 转换、拦截器、静态资源、文件上传。
 *
 * <p>接口统一走 {@code /api/**}，页面与静态资源走 {@code /static/**}，
 * 这样拦截器只需要拦 {@code /api/**}，不必逐个维护放行清单。
 */
@Configuration
@EnableWebMvc
@EnableAspectJAutoProxy(proxyTargetClass = true)
@ComponentScan(basePackages = {
        "com.campus.cms.controller",
        "com.campus.cms.exception",
        // 切面必须定义在 MVC 子容器：BeanPostProcessor 不会从父容器继承，
        // 根容器里的切面代理不到子容器中的 Controller，权限注解会静默失效。
        "com.campus.cms.aspect"
})
/**
 * Spring MVC 子容器配置。
 *
 * <p>负责视图解析器、静态资源放行、两个拦截器、文件上传解析器、全局异常处理。
 * 拦截器顺序有要求：先写用户上下文再校验登录，因为登录拦截器要用到当前用户。
 */
public class SpringMvcConfig implements WebMvcConfigurer {

    /**
     * 全局 ObjectMapper：Java 8 时间类型按 ISO 字符串输出，而不是时间戳数组。
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return mapper;
    }

    /**
     * 拦截器链。
     *
     * <p>顺序很重要：{@link UserContextInterceptor} 必须先执行，
     * 把 session 里的登录用户放进 ThreadLocal，
     * 之后的权限切面（{@code PermissionAspect}）和日志切面才拿得到当前用户。
     * 两个拦截器注册顺序即为执行顺序。
     *
     * <p>页面路径（{@code /index}、{@code /category} …）同样需要登录，
     * 未登录时重定向到登录页；接口路径返回 401 JSON。
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new UserContextInterceptor())
                .addPathPatterns("/api/**", "/index", "/category", "/article/**",
                        "/audit", "/comment", "/attachment", "/search", "/log", "/users")
                .order(1);

        registry.addInterceptor(new LoginInterceptor())
                .addPathPatterns("/api/**", "/index", "/category", "/article/**",
                        "/audit", "/comment", "/attachment", "/search", "/log", "/users")
                .excludePathPatterns("/api/user/login", "/api/user/register", "/login")
                .order(2);
    }

    /**
     * JSP 视图解析器：页面放在 {@code /WEB-INF/views/} 下，后缀 {@code .jsp}。
     *
     * <p>放在 WEB-INF 里是为了禁止浏览器直接访问 JSP 源码路径，
     * 只能通过 Controller 转发进入。
     */
    @Bean
    public InternalResourceViewResolver viewResolver() {
        InternalResourceViewResolver resolver = new InternalResourceViewResolver();
        resolver.setPrefix("/WEB-INF/views/");
        resolver.setSuffix(".jsp");
        return resolver;
    }

    /**
     * 静态资源：前端页面与 lib 都由 DispatcherServlet 转发到 webapp 下真实文件。
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/static/**").addResourceLocations("/static/");
        registry.addResourceHandler("/favicon.ico").addResourceLocations("/static/favicon.ico");
    }

    /**
     * 文件上传解析器：Servlet 3.0 标准方式，不依赖 commons-fileupload。
     * 大小上限在 {@link WebInit#customizeRegistration} 里设置。
     */
    @Bean
    public StandardServletMultipartResolver multipartResolver() {
        StandardServletMultipartResolver resolver = new StandardServletMultipartResolver();
        resolver.setResolveLazily(true);
        return resolver;
    }

    /**
     * 复用上面的 ObjectMapper，并让字符串输出统一 UTF-8。
     */
    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        for (HttpMessageConverter<?> converter : converters) {
            if (converter instanceof MappingJackson2HttpMessageConverter) {
                ((MappingJackson2HttpMessageConverter) converter).setObjectMapper(objectMapper());
            } else if (converter instanceof StringHttpMessageConverter) {
                ((StringHttpMessageConverter) converter).setDefaultCharset(StandardCharsets.UTF_8);
            }
        }
    }
}
