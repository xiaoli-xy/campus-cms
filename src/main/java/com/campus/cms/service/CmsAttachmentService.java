package com.campus.cms.service;

import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.entity.CmsDownloadApply;
import com.campus.cms.entity.CmsDownloadLog;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CmsAttachmentService {
    /**
     * 文件上传
     */
    String upload(MultipartFile file, CmsAttachment attachment);

    /**
     * 保存附件元信息（新增）
     */
    void save(CmsAttachment attachment);

    /**
     * 逻辑删除附件
     */
    boolean removeById(Long id);

    /**
     * 查询全部附件
     */
    List<CmsAttachment> listAll();

    /**
     * 根据id查询附件
     */
    CmsAttachment getById(Long id);

    /**
     * 申请下载密级文件
     */
    void applyDownload(CmsDownloadApply apply);

    /**
     * 审核下载申请
     */
    void auditApply(CmsDownloadApply apply);

    /**
     * 记录下载日志
     */
    void recordLog(CmsDownloadLog log);

    /**
     * 校验是否可以直接下载（非密级 / 审核通过）
     */
    boolean checkDownloadPermission(Long attachmentId, Long userId);
}
