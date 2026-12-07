package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章实体，对应表 cms_article。
 *
 * <p>系统里所有对外发布的内容都是这个实体：通知、新闻、讲座预告、活动报道，
 * 靠 categoryId 区分栏目，靠 status 区分生命周期阶段。
 *
 * <p>三处注解各自负责一件事：@TableLogic 让查询自动追加 deleted = 0；
 * @Version 让更新自动带上版本条件；@TableField(fill) 让时间字段自动填充。
 */
@TableName("cms_article")
public class CmsArticle {

    /** 文章主键，自增 */
    @TableId(value = "article_id", type = IdType.AUTO)
    private Long articleId;

    /** 标题，最长 200 字 */
    private String title;

    /** 摘要，列表页展示，最长 500 字 */
    private String summary;

    /** 正文，允许 HTML，对应 MEDIUMTEXT */
    private String content;

    /** 封面图地址，可为空 */
    private String coverUrl;

    /** 所属栏目 ID，外键指向 cms_category */
    private Long categoryId;

    /** 作者 ID，外键指向 sys_user；数据权限与回避原则都依赖它 */
    private Long authorId;

    /** 状态：0 草稿 1 待审核 2 复审中 3 已发布 4 已驳回 5 已下线 */
    private Integer status;

    /** 是否置顶，由编辑决定 */
    private Integer isTop;

    /** 浏览量，详情接口访问时由数据库原子自增 */
    private Integer viewCount;

    /** 乐观锁版本号，更新时由 MyBatis-Plus 自动加一 */
    @Version
    private Integer version;

    /** 发布时间，终审通过时写入 */
    private LocalDateTime publishTime;

    /** 创建时间，插入时自动填充 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间，更新时自动填充 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除标记 */
    @TableLogic
    private Integer deleted;

    /** 非表字段：关联查询带出的栏目名，仅用于展示 */
    @TableField(exist = false)
    private String categoryName;

    /** 非表字段：关联查询带出的作者账号 */
    @TableField(exist = false)
    private String authorName;

    /** 非表字段：GROUP_CONCAT 聚合出的标签名，逗号分隔 */
    @TableField(exist = false)
    private String tagNames;

    /** 非表字段：详情接口回填的标签 ID 列表 */
    @TableField(exist = false)
    private List<Long> tagIds;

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

    public LocalDateTime getPublishTime() {
        return publishTime;
    }

    public void setPublishTime(LocalDateTime publishTime) {
        this.publishTime = publishTime;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public String getTagNames() {
        return tagNames;
    }

    public void setTagNames(String tagNames) {
        this.tagNames = tagNames;
    }

    public List<Long> getTagIds() {
        return tagIds;
    }

    public void setTagIds(List<Long> tagIds) {
        this.tagIds = tagIds;
    }

}
