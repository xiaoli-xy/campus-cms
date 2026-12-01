package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 机密附件下载授权申请单（丙 · M5）。
 *
 * <p>对应数据表 {@code cms_download_apply}。
 * 仅密级 = 2（机密）的附件需要走「申请 → 审批 → 30 分钟有效下载令牌」流程。
 */
@TableName("cms_download_apply")
public class CmsDownloadApply {

    /** 申请ID */
    @TableId(value = "apply_id", type = IdType.AUTO)
    private Long applyId;

    /** 附件ID */
    private Long attachmentId;

    /** 申请人ID */
    private Long applicantId;

    /** 申请理由 */
    private String reason;

    /** 状态：0待审批 1已通过 2已驳回 3已过期 */
    private Integer status;

    /** 审批人ID（不得与申请人相同） */
    private Long approverId;

    /** 授权失效时间：通过时 = 当前时间 + 30 分钟 */
    private LocalDateTime expireTime;

    /** 申请时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    public Long getApplyId() {
        return applyId;
    }

    public void setApplyId(Long applyId) {
        this.applyId = applyId;
    }

    public Long getAttachmentId() {
        return attachmentId;
    }

    public void setAttachmentId(Long attachmentId) {
        this.attachmentId = attachmentId;
    }

    public Long getApplicantId() {
        return applicantId;
    }

    public void setApplicantId(Long applicantId) {
        this.applicantId = applicantId;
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

    public Long getApproverId() {
        return approverId;
    }

    public void setApproverId(Long approverId) {
        this.approverId = approverId;
    }

    public LocalDateTime getExpireTime() {
        return expireTime;
    }

    public void setExpireTime(LocalDateTime expireTime) {
        this.expireTime = expireTime;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
