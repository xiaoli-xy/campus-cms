package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 审批记录表
 *
 * <p>对应数据表 {@code cms_audit_record}。
 */
@TableName("cms_audit_record")
public class CmsAuditRecord {

    /** 记录ID */
    @TableId(value = "record_id", type = IdType.AUTO)
    private Long recordId;

    /** 对应任务ID */
    private Long taskId;

    /** 文章ID */
    private Long articleId;

    /** 审核人ID */
    private Long auditorId;

    /** 结论：1通过 2驳回 */
    private Integer result;

    /** 审核意见 */
    private String opinion;

    /** 审批耗时（毫秒） */
    private Long costTime;

    /** 审核时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 审核人账号（关联查询填充，非本表字段） */
    @TableField(exist = false)
    private String auditorName;

    /** 文章标题（关联查询填充，非本表字段） */
    @TableField(exist = false)
    private String articleTitle;

    public Long getRecordId() {
        return recordId;
    }

    public void setRecordId(Long recordId) {
        this.recordId = recordId;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public Long getArticleId() {
        return articleId;
    }

    public void setArticleId(Long articleId) {
        this.articleId = articleId;
    }

    public Long getAuditorId() {
        return auditorId;
    }

    public void setAuditorId(Long auditorId) {
        this.auditorId = auditorId;
    }

    public Integer getResult() {
        return result;
    }

    public void setResult(Integer result) {
        this.result = result;
    }

    public String getOpinion() {
        return opinion;
    }

    public void setOpinion(String opinion) {
        this.opinion = opinion;
    }

    public Long getCostTime() {
        return costTime;
    }

    public void setCostTime(Long costTime) {
        this.costTime = costTime;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public String getAuditorName() {
        return auditorName;
    }

    public void setAuditorName(String auditorName) {
        this.auditorName = auditorName;
    }

    public String getArticleTitle() {
        return articleTitle;
    }

    public void setArticleTitle(String articleTitle) {
        this.articleTitle = articleTitle;
    }

}
