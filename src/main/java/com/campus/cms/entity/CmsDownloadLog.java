package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 附件下载日志表。
 *
 * <p>对应数据表 {@code cms_download_log}。
 */
@TableName("cms_download_log")
public class CmsDownloadLog {

    /** 日志ID */
    @TableId(value = "log_id", type = IdType.AUTO)
    private Long logId;

    /** 附件ID */
    private Long attachmentId;

    /** 下载人ID */
    private Long userId;

    /** 下载时的文件名快照 */
    private String originName;

    /** 下载方式：SINGLE / BATCH */
    private String downloadMode;

    /** 客户端IP */
    private String clientIp;

    /** 下载日期（按天去重计数） */
    private LocalDate logDate;

    /** 下载时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 下载人账号（关联查询填充，非本表字段） */
    @TableField(exist = false)
    private String username;

    /** 附件名（关联查询填充，非本表字段） */
    @TableField(exist = false)
    private String attachmentName;

    public Long getLogId() {
        return logId;
    }

    public void setLogId(Long logId) {
        this.logId = logId;
    }

    public Long getAttachmentId() {
        return attachmentId;
    }

    public void setAttachmentId(Long attachmentId) {
        this.attachmentId = attachmentId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getOriginName() {
        return originName;
    }

    public void setOriginName(String originName) {
        this.originName = originName;
    }

    public String getDownloadMode() {
        return downloadMode;
    }

    public void setDownloadMode(String downloadMode) {
        this.downloadMode = downloadMode;
    }

    public String getClientIp() {
        return clientIp;
    }

    public void setClientIp(String clientIp) {
        this.clientIp = clientIp;
    }

    public LocalDate getLogDate() {
        return logDate;
    }

    public void setLogDate(LocalDate logDate) {
        this.logDate = logDate;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getAttachmentName() {
        return attachmentName;
    }

    public void setAttachmentName(String attachmentName) {
        this.attachmentName = attachmentName;
    }

}
