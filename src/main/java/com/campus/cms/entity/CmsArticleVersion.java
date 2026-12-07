package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 文章版本快照，对应表 cms_article_version。
 *
 * <p>每次保存文章写一条完整快照，回滚时把历史内容写回主表。
 * 快照只记录内容字段，不记录状态：状态变化属于轨迹表的事。
 * 版本序号在同一篇文章内递增，只增不减，回滚动作本身也会留一版。
 */
@TableName("cms_article_version")
public class CmsArticleVersion {

    /** 快照主键 */
    @TableId(value = "version_id", type = IdType.AUTO)
    private Long versionId;

    /** 所属文章 ID */
    private Long articleId;

    /** 版本序号，同一文章内递增 */
    private Integer versionNo;

    /** 该版本的标题 */
    private String title;

    /** 该版本的摘要 */
    private String summary;

    /** 该版本的正文 */
    private String content;

    /** 产生该版本的编辑人 */
    private Long editorId;

    /** 快照生成时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 非表字段：编辑人账号，展示用 */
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
