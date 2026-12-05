package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 文章表（甲 · M1）。
 *
 * <p>本类为编译骨架，字段与 {@code cms_article} 表对齐；
 * 增删改、版本快照、乐观锁并发编辑等逻辑由甲在本模块内完成。
 */
@TableName("cms_article")
public class CmsArticle {

    @TableId(value = "article_id", type = IdType.AUTO)
    private Long articleId;

    private String title;
    private String summary;
    private String content;
    private String coverUrl;
    private Long categoryId;
    private Long authorId;
    private Integer status;
    private Integer isTop;
    private Integer viewCount;
    private Integer version;

    @TableLogic
    private Integer deleted;

    public Long getArticleId() {
        return articleId;
    }

    public void setArticleId(Long articleId) {
        this.articleId = articleId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = authorId;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getIsTop() {
        return isTop;
    }

    public void setIsTop(Integer isTop) {
        this.isTop = isTop;
    }

    public Integer getViewCount() {
        return viewCount;
    }

    public void setViewCount(Integer viewCount) {
        this.viewCount = viewCount;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    /**
     * 栏目名称：数据库里没有这一列（表里只有 category_id），
     * 由 PageController 在渲染页面前按 category_id 填进来，
     * 所以必须标 exist = false，否则 MyBatis-Plus 会把它当成表字段拼进 SQL。
     */
    @com.baomidou.mybatisplus.annotation.TableField(exist = false)
    private String categoryName;

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }
}
