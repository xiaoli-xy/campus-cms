package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 附件表 cms_attachment
 * 注意：项目 pom.xml 没有 Lombok 依赖，此处不使用 @Data，全部手写 getter/setter。
 */
@TableName("cms_attachment")
public class CmsAttachment {

    /** attachment_id BIGINT 主键 */
    @TableId(value = "attachment_id", type = IdType.AUTO)
    private Long attachmentId;

    /** origin_name 原始文件名 */
    private String originName;

    /** store_name 存储文件名 */
    private String storeName;

    /** file_path 存储路径 */
    private String filePath;

    /** ext 扩展名 */
    private String ext;

    /** file_size 文件大小（字节） */
    private Long fileSize;

    /** content_type MIME 类型 */
    private String contentType;

    /** md5 文件摘要 */
    private String md5;

    /** secret_level 密级 */
    private Integer secretLevel;

    /** uploader_id 上传人 */
    private Long uploaderId;

    /** article_id 所属文章 */
    private Long articleId;

    /** download_count 下载次数 */
    private Long downloadCount;

    /** status 状态 */
    private Integer status;

    /** create_time 创建时间 */
    private LocalDateTime createTime;

    /** deleted 逻辑删除 */
    private Integer deleted;

    public Long getAttachmentId() {
        return attachmentId;
    }

    public void setAttachmentId(Long attachmentId) {
        this.attachmentId = attachmentId;
    }

    public String getOriginName() {
        return originName;
    }

    public void setOriginName(String originName) {
        this.originName = originName;
    }

    public String getStoreName() {
        return storeName;
    }

    public void setStoreName(String storeName) {
        this.storeName = storeName;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getExt() {
        return ext;
    }

    public void setExt(String ext) {
        this.ext = ext;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public String getMd5() {
        return md5;
    }

    public void setMd5(String md5) {
        this.md5 = md5;
    }

    public Integer getSecretLevel() {
        return secretLevel;
    }

    public void setSecretLevel(Integer secretLevel) {
        this.secretLevel = secretLevel;
    }

    public Long getUploaderId() {
        return uploaderId;
    }

    public void setUploaderId(Long uploaderId) {
        this.uploaderId = uploaderId;
    }

    public Long getArticleId() {
        return articleId;
    }

    public void setArticleId(Long articleId) {
        this.articleId = articleId;
    }

    public Long getDownloadCount() {
        return downloadCount;
    }

    public void setDownloadCount(Long downloadCount) {
        this.downloadCount = downloadCount;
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

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }
}
