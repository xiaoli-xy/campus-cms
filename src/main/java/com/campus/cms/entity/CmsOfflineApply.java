package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 文章下线申请表
 *
 * <p>对应数据表 {@code cms_offline_apply}。
 */
@TableName("cms_offline_apply")
public class CmsOfflineApply {

    /** 申请ID */
    @TableId(value = "apply_id", type = IdType.AUTO)
    private Long applyId;

    /** 文章ID */
    private Long articleId;

    /** 申请人ID */
    private Long applicantId;

    /** 下线理由 */
    private String reason;

    /** 0待审批 1已通过 2已驳回 */
    private Integer status;

    /** 审批人ID（不得与申请人相同） */
    private Long approverId;

    /** 审批意见 */
    private String approveOpinion;

    /** 审批时间 */
    private LocalDateTime approveTime;

    /** 申请时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 文章标题（关联查询填充，非本表字段） */
    @TableField(exist = false)
    private String articleTitle;

    /** 申请人账号（关联查询填充，非本表字段） */
    @TableField(exist = false)
    private String applicantName;

    /** 审批人账号（关联查询填充，非本表字段） */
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
