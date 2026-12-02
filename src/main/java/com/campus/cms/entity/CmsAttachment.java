package com.campus.cms.entity;


import java.util.Date;

public class CmsAttachment {
    private Integer id;
    private String fileName;
    private String filePath;
    private String fileMd5;
    private Long fileSize;
    private String fileType;
    private Integer articleId;
    private Integer uploadUserId;
    private Integer secretLevel; // 密级 0公开 1内部 2保密
    private Date createTime;

    // 无参构造
    public CmsAttachment(){}

    // getter & setter
    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getFileMd5() { return fileMd5; }
    public void setFileMd5(String fileMd5) { this.fileMd5 = fileMd5; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }
    public Integer getArticleId() { return articleId; }
    public void setArticleId(Integer articleId) { this.articleId = articleId; }
    public Integer getUploadUserId() { return uploadUserId; }
    public void setUploadUserId(Integer uploadUserId) { this.uploadUserId = uploadUserId; }
    public Integer getSecretLevel() { return secretLevel; }
    public void setSecretLevel(Integer secretLevel) { this.secretLevel = secretLevel; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
