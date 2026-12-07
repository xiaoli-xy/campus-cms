package com.campus.cms.exception;

/**
 * 业务异常。
 *
 * <p>携带业务状态码与中文提示，由全局异常处理器转换成 Result 返回。
 * Service 层校验失败一律抛这个异常，而不是返回 null 或布尔值。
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
