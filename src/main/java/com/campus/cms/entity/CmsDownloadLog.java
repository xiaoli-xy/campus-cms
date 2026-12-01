package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 附件下载日志表（丙 · M5）。
 *
 * <p>对应数据表 {@code cms_download_log}。
 * 唯一索引 {@code (attachment_id, user_id, log_date)} 实现按天去重计数：
 * 同一天同一人对同一附件只记一条，既防刷下载量，也避免记录膨胀。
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

    /** 下载方式：SINGLE单文件 / BATCH批量 */
    private String downloadMode;

    /** 客户端IP */
    private String clientIp;

    /** 下载日期（用于按天去重计数） */
    private LocalDate logDate;

    /** 下载时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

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
}
