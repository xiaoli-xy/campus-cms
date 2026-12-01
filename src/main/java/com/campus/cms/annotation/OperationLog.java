package com.campus.cms.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 操作日志注解（公共模块）。
 *
 * <p>标在需要留痕的 Controller 方法上，由 {@code OperationLogAspect} 自动写入
 * {@code sys_operation_log}，记录「谁、什么时间、调用了什么接口、耗时多久、成功与否」。
 *
 * <p>用注解而不是在每个方法里手写插入日志，是为了让业务代码与审计逻辑解耦：
 * 加日志只需加一行注解，不需要改业务方法体。
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperationLog {

    /** 操作描述，如「审核通过文章」 */
    String value();

    /** 是否记录请求参数（含敏感信息的方法可关掉） */
    boolean saveParams() default true;
}
