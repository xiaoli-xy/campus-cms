package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 评论表。
 *
 * <p>对应数据表 {@code cms_comment}。
 */
@TableName("cms_comment")
public class CmsComment {

    /** 评论ID */
    @TableId(value = "comment_id", type = IdType.AUTO)
    private Long commentId;

    /** 所属文章ID */
    private Long articleId;

    /** 评论人ID */
    private Long userId;

    /** 父评论ID；null 为一级评论 */
    private Long parentId;

    /** 评论内容（已做敏感词替换） */
    private String content;

    /** 状态：0待审 1正常 2已屏蔽 */
    private Integer status;

    /** 点赞数 */
    private Integer likeCount;

    /** 评论时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 逻辑删除：0未删 1已删 */
    @TableLogic
    private Integer deleted;

    /** 评论人账号（关联查询填充，非本表字段） */
    @TableField(exist = false)
    private String username;

    /** 文章标题（关联查询填充，非本表字段） */
    @TableField(exist = false)
    private String articleTitle;

    /** 子评论（楼中楼，组装时填充，非本表字段） */
    @TableField(exist = false)
    private List<CmsComment> children;

    public Long getCommentId() {
        return commentId;
    }

    public void setCommentId(Long commentId) {
        this.commentId = commentId;
    }

    public Long getArticleId() {
        return articleId;
    }

    public void setArticleId(Long articleId) {
        this.articleId = articleId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Integer likeCount) {
        this.likeCount = likeCount;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getArticleTitle() {
        return articleTitle;
    }

    public void setArticleTitle(String articleTitle) {
        this.articleTitle = articleTitle;
    }

    public List<CmsComment> getChildren() {
        return children;
    }

    public void setChildren(List<CmsComment> children) {
        this.children = children;
    }

}
