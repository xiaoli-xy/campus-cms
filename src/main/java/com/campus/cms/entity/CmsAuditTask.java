package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 审批任务表（待办驱动）
 *
 * <p>对应数据表 {@code cms_audit_task}。
 */
@TableName("cms_audit_task")
public class CmsAuditTask {

    /** 任务ID */
    @TableId(value = "task_id", type = IdType.AUTO)
    private Long taskId;

    /** 文章ID */
    private Long articleId;

    /** 审批节点：EDITOR 初审 / CHIEF 终审 */
    private String nodeCode;

    /** 处理角色编码 */
    private String assigneeRole;

    /** 具体处理人；null 表示该角色下所有人可见 */
    private Long assigneeId;

    /** 0待办 1已办 2作废 */
    private Integer status;

    /** 任务生成时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 处理完成时间 */
    private LocalDateTime finishTime;

    /** 文章标题（关联查询填充，非本表字段） */
    @TableField(exist = false)
    private String articleTitle;

    /** 作者账号（关联查询填充，非本表字段） */
    @TableField(exist = false)
    private String authorName;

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

    public String getNodeCode() {
        return nodeCode;
    }

    public void setNodeCode(String nodeCode) {
        this.nodeCode = nodeCode;
    }

    public String getAssigneeRole() {
        return assigneeRole;
    }

    public void setAssigneeRole(String assigneeRole) {
        this.assigneeRole = assigneeRole;
    }

    public Long getAssigneeId() {
        return assigneeId;
    }

    public void setAssigneeId(Long assigneeId) {
        this.assigneeId = assigneeId;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getFinishTime() {
        return finishTime;
    }

    public void setFinishTime(LocalDateTime finishTime) {
        this.finishTime = finishTime;
    }

    public String getArticleTitle() {
        return articleTitle;
    }

    public void setArticleTitle(String articleTitle) {
        this.articleTitle = articleTitle;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

}
