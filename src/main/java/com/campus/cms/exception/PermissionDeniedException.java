package com.campus.cms.exception;

/**
 * 权限不足异常，由权限切面抛出，全局处理器把它转成 403。
 */
public class PermissionDeniedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PermissionDeniedException(String message) {
        super(message);
    }
}
