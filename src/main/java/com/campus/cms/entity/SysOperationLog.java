package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 操作日志实体，对应表 sys_operation_log。
 *
 * <p>由 OperationLogAspect 自动写入：谁、什么时候、调了哪个方法、传了什么参数、
 * 耗时多久、成功还是失败。这张表增长最快，目前已有三百余条记录。
 */
@TableName("sys_operation_log")
public class SysOperationLog {

    /** 日志主键 */
    @TableId(value = "log_id", type = IdType.AUTO)
    private Long logId;

    /** 操作人 ID */
    private Long userId;

    /** 操作人账号，冗余存储便于直接查询 */
    private String username;

    /** 操作描述，取注解上的 value */
    private String operation;

    /** 类名.方法名 */
    private String method;

    /** 请求地址 */
    private String requestUri;

    /** 来源 IP */
    private String requestIp;

    /** 请求参数 JSON */
    private String params;

    /** 结果：1 成功 0 失败 */
    private Integer status;

    /** 失败时的异常信息 */
    private String errorMsg;

    /** 执行耗时（毫秒） */
    private Long executeTime;

    /** 发生时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    public Long getLogId() {
        return logId;
    }

    public void setLogId(Long logId) {
        this.logId = logId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getRequestUri() {
        return requestUri;
    }

    public void setRequestUri(String requestUri) {
        this.requestUri = requestUri;
    }

    public String getRequestIp() {
        return requestIp;
    }

    public void setRequestIp(String requestIp) {
        this.requestIp = requestIp;
    }

    public String getParams() {
        return params;
    }

    public void setParams(String params) {
        this.params = params;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getErrorMsg() {
        return errorMsg;
    }

    public void setErrorMsg(String errorMsg) {
        this.errorMsg = errorMsg;
    }

    public Long getExecuteTime() {
        return executeTime;
    }

    public void setExecuteTime(Long executeTime) {
        this.executeTime = executeTime;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

}
