package com.campus.cms.exception;

/**
 * 业务异常（公共模块）。
 *
 * <p>凡是「用户操作不合规」而不是「系统坏了」的情况，都抛这个异常，
 * 由 {@link GlobalExceptionHandler} 统一转成 {@code {code, message, data}}。
 *
 * <p>继承 {@link RuntimeException} 是必须的：Spring 的 {@code @Transactional}
 * 默认只对 RuntimeException 回滚，用受检异常会导致事务不回滚。
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int code;

    public BusinessException(String message) {
        this(400, message);
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
