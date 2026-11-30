package com.campus.cms.exception;

/**
 * 权限不足异常（公共模块）。
 *
 * <p>由 {@code PermissionAspect} 在校验失败时抛出，全局异常处理转成 403。
 */
public class PermissionDeniedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PermissionDeniedException(String message) {
        super(message);
    }
}
