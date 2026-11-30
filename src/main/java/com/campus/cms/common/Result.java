package com.campus.cms.common;

import java.io.Serializable;

/**
 * 统一返回结构（公共模块）。
 *
 * <p>所有接口固定返回 {@code {code, message, data}} 三段：
 * <ul>
 *   <li>{@code code = 200} 成功，{@code data} 为业务数据</li>
 *   <li>{@code code = 400} 参数校验失败</li>
 *   <li>{@code code = 401} 未登录</li>
 *   <li>{@code code = 403} 权限不足</li>
 *   <li>{@code code = 404} 资源不存在</li>
 *   <li>{@code code = 500} 服务端异常</li>
 * </ul>
 * 前端只需判断 {@code code === 200}，不必解析 HTTP 状态码。
 */
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int SUCCESS = 200;
    public static final int BAD_REQUEST = 400;
    public static final int UNAUTHORIZED = 401;
    public static final int FORBIDDEN = 403;
    public static final int NOT_FOUND = 404;
    public static final int ERROR = 500;

    private int code;
    private String message;
    private T data;

    public Result() {
    }

    public Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> Result<T> ok() {
        return new Result<>(SUCCESS, "操作成功", null);
    }

    public static <T> Result<T> ok(T data) {
        return new Result<>(SUCCESS, "操作成功", data);
    }

    public static <T> Result<T> ok(String message, T data) {
        return new Result<>(SUCCESS, message, data);
    }

    public static <T> Result<T> fail(String message) {
        return new Result<>(ERROR, message, null);
    }

    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null);
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}
