package com.campus.cms.exception;

import com.campus.cms.common.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;

import javax.servlet.http.HttpServletRequest;
import javax.validation.ConstraintViolation;
import javax.validation.ConstraintViolationException;
import java.util.stream.Collectors;

/**
 * 全局统一异常处理（公共模块）。
 *
 * <p>所有异常都收敛成 {@code {code, message, data}}，前端只看 code。
 * <p>原则：给用户看的提示要具体，暴露给前端的堆栈要为零。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 业务异常：可预期的用户操作问题 */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusiness(BusinessException e) {
        return Result.fail(e.getCode(), e.getMessage());
    }

    /** 权限不足 */
    @ExceptionHandler(PermissionDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Result<Void> handlePermissionDenied(PermissionDeniedException e) {
        return Result.fail(Result.FORBIDDEN, e.getMessage());
    }

    /** @Valid 作用于 @RequestBody 时抛这个 */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleArgumentNotValid(MethodArgumentNotValidException e) {
        FieldError first = e.getBindingResult().getFieldError();
        String msg = first == null ? "参数校验失败"
                : first.getField() + "：" + first.getDefaultMessage();
        return Result.fail(Result.BAD_REQUEST, msg);
    }

    /** 表单/查询参数绑定校验失败 */
    @ExceptionHandler(BindException.class)
    public Result<Void> handleBind(BindException e) {
        FieldError first = e.getBindingResult().getFieldError();
        String msg = first == null ? "参数校验失败"
                : first.getField() + "：" + first.getDefaultMessage();
        return Result.fail(Result.BAD_REQUEST, msg);
    }

    /** 方法参数上的 @NotBlank / @Min 等约束 */
    @ExceptionHandler(ConstraintViolationException.class)
    public Result<Void> handleConstraintViolation(ConstraintViolationException e) {
        String msg = e.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining("；"));
        return Result.fail(Result.BAD_REQUEST, msg.isEmpty() ? "参数校验失败" : msg);
    }

    /** 上传超限 */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleMaxUpload(MaxUploadSizeExceededException e) {
        return Result.fail(Result.BAD_REQUEST, "文件超过大小限制，请压缩后再上传");
    }

    /** 404：WebInit 里开启了 throwExceptionIfNoHandlerFound */
    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Result<Void> handleNotFound(NoHandlerFoundException e) {
        return Result.fail(Result.NOT_FOUND, "接口不存在：" + e.getRequestURL());
    }

    /** 请求方法不支持，例如用 GET 调了 POST 接口 */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<Void> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        return Result.fail(Result.BAD_REQUEST, "不支持的请求方式：" + e.getMethod());
    }

    /** 兜底：任何未预料的异常都不把堆栈抛给前端 */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleOther(Exception e, HttpServletRequest request) {
        log.error("请求 {} 发生未预期异常", request.getRequestURI(), e);
        return Result.fail(Result.ERROR, "系统繁忙，请稍后再试");
    }
}
