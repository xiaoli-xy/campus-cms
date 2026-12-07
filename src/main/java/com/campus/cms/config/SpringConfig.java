package com.campus.cms.config;

import com.alibaba.druid.pool.DruidDataSource;
import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.BlockAttackInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.bind.annotation.ControllerAdvice;

import javax.sql.DataSource;

/**
 * 根容器（Spring）配置：数据源、MyBatis-Plus、事务。
 *
 * <p>Bean 依赖顺序：
 * <pre>
 * jdbc.properties → DataSource → SqlSessionFactory → Mapper 代理 → Service
 *                                              ↘ transactionManager
 * </pre>
 *
 * <p>扫描时排除 {@link Controller} 与 {@link ControllerAdvice}，
 * 它们只属于 MVC 子容器，避免同一 Bean 被创建两次（会导致事务与 AOP 失效）。
 *
 * <p><b>注意</b>：这里用 MyBatis-Plus 的 {@link MybatisSqlSessionFactoryBean}，
 * 而不是原生 MyBatis 的 SqlSessionFactoryBean。用错的话项目照样能启动，
 * 但分页插件、乐观锁、逻辑删除会全部静默失效。
 */
@Configuration
@ComponentScan(basePackages = "com.campus.cms",
        excludeFilters = {
                @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = Controller.class),
                @ComponentScan.Filter(type = FilterType.ANNOTATION, classes = ControllerAdvice.class),
                // 切面必须放进 MVC 子容器才能代理 Controller，见 SpringMvcConfig
                @ComponentScan.Filter(type = FilterType.REGEX, pattern = "com\\.campus\\.cms\\.aspect\\..*")
        })
/**
 * Spring 根容器配置。
 *
 * <p>负责数据源、事务管理器、MyBatis 的 SqlSessionFactory、Service 扫描。
 * 这里不做 MVC 相关配置：视图解析与拦截器放在 SpringMvcConfig 的子容器里，
 * 两个容器职责分开，避免 Service 被 MVC 的 Bean 污染。
 */
@PropertySource("classpath:jdbc.properties")
@MapperScan("com.campus.cms.mapper")
@EnableTransactionManagement
public class SpringConfig {

    @Value("${jdbc.driver}")
    private String driver;

    @Value("${jdbc.url}")
    private String url;

    @Value("${jdbc.username}")
    private String username;

    @Value("${jdbc.password}")
    private String password;

    /**
     * Druid 连接池。
     * 不调用 init()：MySQL 没启动时应用仍能启动，第一次取连接才报错，便于排错。
     */
    @Bean(destroyMethod = "close")
    public DataSource dataSource() {
        DruidDataSource ds = new DruidDataSource();
        ds.setDriverClassName(driver);
        ds.setUrl(url);
        ds.setUsername(username);
        ds.setPassword(password);
        ds.setInitialSize(0);
        ds.setMinIdle(1);
        ds.setMaxActive(10);
        ds.setMaxWait(3000);
        ds.setValidationQuery("SELECT 1");
        ds.setTestWhileIdle(true);
        ds.setTestOnBorrow(false);
        return ds;
    }

    /**
     * MyBatis-Plus 插件链。
     * <p>顺序要求：乐观锁 → 分页 → 防全表更新删除。
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        interceptor.addInnerInterceptor(new BlockAttackInnerInterceptor());
        return interceptor;
    }

    /**
     * MyBatis-Plus 全局配置。
     * <p>逻辑删除与自动填充都必须在代码里显式装配——
     * SSM 环境没有 Spring Boot 的自动配置，少配一项都不会报错，
     * 而是「静默失效」：删除变成物理删除、时间字段写入 null。
     */
    private GlobalConfig globalConfig(MyMetaObjectHandler metaObjectHandler) {
        GlobalConfig globalConfig = new GlobalConfig();
        globalConfig.setBanner(false);
        // 自动填充处理器：不设置的话 @TableField(fill = ...) 完全不起作用
        globalConfig.setMetaObjectHandler(metaObjectHandler);

        GlobalConfig.DbConfig dbConfig = new GlobalConfig.DbConfig();
        dbConfig.setIdType(IdType.AUTO);
        dbConfig.setLogicDeleteField("deleted");
        dbConfig.setLogicDeleteValue("1");
        dbConfig.setLogicNotDeleteValue("0");
        globalConfig.setDbConfig(dbConfig);

        return globalConfig;
    }

    @Bean
    public SqlSessionFactory sqlSessionFactory(DataSource dataSource,
                                               MyMetaObjectHandler metaObjectHandler) throws Exception {
        MybatisSqlSessionFactoryBean factoryBean = new MybatisSqlSessionFactoryBean();
        factoryBean.setDataSource(dataSource);
        factoryBean.setConfigLocation(new ClassPathResource("mybatis-config.xml"));
        factoryBean.setMapperLocations(
                new PathMatchingResourcePatternResolver().getResources("classpath*:mapper/*.xml"));
        factoryBean.setGlobalConfig(globalConfig(metaObjectHandler));
        factoryBean.setPlugins(mybatisPlusInterceptor());
        return factoryBean.getObject();
    }

    /**
     * 事务管理器：{@code @Transactional} 靠它 begin / commit / rollback。
     */
    @Bean
    public DataSourceTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}
