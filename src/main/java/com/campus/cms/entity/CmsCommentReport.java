package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 评论举报单表。
 *
 * <p>对应数据表 {@code cms_comment_report}。
 */
@TableName("cms_comment_report")
public class CmsCommentReport {

    /** 举报单ID */
    @TableId(value = "report_id", type = IdType.AUTO)
    private Long reportId;

    /** 被举报评论ID */
    private Long commentId;

    /** 举报人ID */
    private Long reporterId;

    /** 举报理由 */
    private String reason;

    /** 0待处理 1已处理 2已驳回 */
    private Integer status;

    /** 处置结果：1忽略 2屏蔽 3删除 */
    private Integer handleResult;

    /** 处理人ID（不得与举报人相同） */
    private Long handlerId;

    /** 处理说明 */
    private String handleRemark;

    /** 处理时间 */
    private LocalDateTime handleTime;

    /** 举报时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 被举报评论内容（关联查询填充，非本表字段） */
    @TableField(exist = false)
    private String commentContent;

    /** 举报人账号（关联查询填充，非本表字段） */
    @TableField(exist = false)
    private String reporterName;

    /** 处理人账号（关联查询填充，非本表字段） */
    @TableField(exist = false)
    private String handlerName;

    public Long getReportId() {
        return reportId;
    }

    public void setReportId(Long reportId) {
        this.reportId = reportId;
    }

    public Long getCommentId() {
        return commentId;
    }

    public void setCommentId(Long commentId) {
        this.commentId = commentId;
    }

    public Long getReporterId() {
        return reporterId;
    }

    public void setReporterId(Long reporterId) {
        this.reporterId = reporterId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getHandleResult() {
        return handleResult;
    }

    public void setHandleResult(Integer handleResult) {
        this.handleResult = handleResult;
    }

    public Long getHandlerId() {
        return handlerId;
    }

    public void setHandlerId(Long handlerId) {
        this.handlerId = handlerId;
    }

    public String getHandleRemark() {
        return handleRemark;
    }

    public void setHandleRemark(String handleRemark) {
        this.handleRemark = handleRemark;
    }

    public LocalDateTime getHandleTime() {
        return handleTime;
    }

    public void setHandleTime(LocalDateTime handleTime) {
        this.handleTime = handleTime;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public String getCommentContent() {
        return commentContent;
    }

    public void setCommentContent(String commentContent) {
        this.commentContent = commentContent;
    }

    public String getReporterName() {
        return reporterName;
    }

    public void setReporterName(String reporterName) {
        this.reporterName = reporterName;
    }

    public String getHandlerName() {
        return handlerName;
    }

    public void setHandlerName(String handlerName) {
        this.handlerName = handlerName;
    }

}
