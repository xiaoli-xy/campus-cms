package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 下线申请实体，对应表 cms_offline_apply。
 *
 * <p>已发布内容需要撤下时，作者提交一张申请单，总编审批。
 * 申请阶段文章状态不变，审批通过后才置为已下线，这样审批期间内容仍正常展示。
 */
@TableName("cms_offline_apply")
public class CmsOfflineApply {

    /** 申请单主键 */
    @TableId(value = "apply_id", type = IdType.AUTO)
    private Long applyId;

    /** 文章 ID */
    private Long articleId;

    /** 申请人 ID */
    private Long applicantId;

    /** 下线理由，不能为空 */
    private String reason;

    /** 状态：0 待审批 1 已通过 2 已驳回 */
    private Integer status;

    /** 审批人 ID */
    private Long approverId;

    /** 审批意见 */
    private String approveOpinion;

    /** 审批时间 */
    private LocalDateTime approveTime;

    /** 申请时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 非表字段：文章标题，列表展示用 */
    @TableField(exist = false)
    private String articleTitle;

    /** 非表字段：申请人账号 */
    @TableField(exist = false)
    private String applicantName;

    /** 非表字段：审批人账号 */
    @TableField(exist = false)
    private String approverName;

    public Long getApplyId() {
        return applyId;
    }

    public void setApplyId(Long applyId) {
        this.applyId = applyId;
    }

    public Long getArticleId() {
        return articleId;
    }

    public void setArticleId(Long articleId) {
        this.articleId = articleId;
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

    public String getApproveOpinion() {
        return approveOpinion;
    }

    public void setApproveOpinion(String approveOpinion) {
        this.approveOpinion = approveOpinion;
    }

    public LocalDateTime getApproveTime() {
        return approveTime;
    }

    public void setApproveTime(LocalDateTime approveTime) {
        this.approveTime = approveTime;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public String getArticleTitle() {
        return articleTitle;
    }

    public void setArticleTitle(String articleTitle) {
        this.articleTitle = articleTitle;
    }

    public String getApplicantName() {
        return applicantName;
    }

    public void setApplicantName(String applicantName) {
        this.applicantName = applicantName;
    }

    public String getApproverName() {
        return approverName;
    }

    public void setApproverName(String approverName) {
        this.approverName = approverName;
    }

}
