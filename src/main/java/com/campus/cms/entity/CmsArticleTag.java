package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 文章与标签的关联实体，对应表 cms_article_tag。
 *
 * <p>多对多的中间表。绑定标签时先删掉这篇文章的旧关联再整体插入，
 * 这样编辑页取消勾选某个标签也能正确同步。
 */
@TableName("cms_article_tag")
public class CmsArticleTag {

    /** 关联主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 文章 ID */
    private Long articleId;

    /** 标签 ID */
    private Long tagId;

    /** 绑定时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getArticleId() {
        return articleId;
    }

    public void setArticleId(Long articleId) {
        this.articleId = articleId;
    }

    public Long getTagId() {
        return tagId;
    }

    public void setTagId(Long tagId) {
        this.tagId = tagId;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

}
