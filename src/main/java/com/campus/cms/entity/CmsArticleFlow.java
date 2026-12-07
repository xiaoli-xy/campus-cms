package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 文章状态轨迹，对应表 cms_article_flow。
 *
 * <p>每次状态变化写一条记录，详情页的时间线就是查这张表。
 * fromStatus 允许为空，表示文章刚创建、还没有上一个状态。
 */
@TableName("cms_article_flow")
public class CmsArticleFlow {

    /** 轨迹主键 */
    @TableId(value = "flow_id", type = IdType.AUTO)
    private Long flowId;

    /** 所属文章 ID */
    private Long articleId;

    /** 变化前状态，新建时为空 */
    private Integer fromStatus;

    /** 变化后状态 */
    private Integer toStatus;

    /** 操作人 ID */
    private Long operatorId;

    /** 非表字段：操作人账号，展示用 */
    private String operatorName;

    /** 备注，如“提交审核”“终审通过，发布” */
    private String remark;

    /** 发生时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    public Long getFlowId() {
        return flowId;
    }

    public void setFlowId(Long flowId) {
        this.flowId = flowId;
    }

    public Long getArticleId() {
        return articleId;
    }

    public void setArticleId(Long articleId) {
        this.articleId = articleId;
    }

    public Integer getFromStatus() {
        return fromStatus;
    }

    public void setFromStatus(Integer fromStatus) {
        this.fromStatus = fromStatus;
    }

    public Integer getToStatus() {
        return toStatus;
    }

    public void setToStatus(Integer toStatus) {
        this.toStatus = toStatus;
    }

    public Long getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Long operatorId) {
        this.operatorId = operatorId;
    }

    public String getOperatorName() {
        return operatorName;
    }

    public void setOperatorName(String operatorName) {
        this.operatorName = operatorName;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

}
