package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 文章版本快照表。
 *
 * <p>对应数据表 {@code cms_article_version}。
 */
@TableName("cms_article_version")
public class CmsArticleVersion {

    /** 版本ID */
    @TableId(value = "version_id", type = IdType.AUTO)
    private Long versionId;

    /** 文章ID */
    private Long articleId;

    /** 版本序号，从 1 递增 */
    private Integer versionNo;

    /** 该版本标题快照 */
    private String title;

    /** 该版本摘要快照 */
    private String summary;

    /** 该版本正文快照 */
    private String content;

    /** 本次编辑人 */
    private Long editorId;

    /** 保存时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 编辑人账号（关联查询填充，非本表字段） */
    @TableField(exist = false)
    private String editorName;

    public Long getVersionId() {
        return versionId;
    }

    public void setVersionId(Long versionId) {
        this.versionId = versionId;
    }

    public Long getArticleId() {
        return articleId;
    }

    public void setArticleId(Long articleId) {
        this.articleId = articleId;
    }

    public Integer getVersionNo() {
        return versionNo;
    }

    public void setVersionNo(Integer versionNo) {
        this.versionNo = versionNo;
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

    public Long getEditorId() {
        return editorId;
    }

    public void setEditorId(Long editorId) {
        this.editorId = editorId;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public String getEditorName() {
        return editorName;
    }

    public void setEditorName(String editorName) {
        this.editorName = editorName;
    }

}
