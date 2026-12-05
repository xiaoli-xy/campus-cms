package com.campus.cms.controller;

import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.service.CmsAttachmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/attachment")
public class CmsAttachmentController {

    @Autowired
    private CmsAttachmentService attachmentService;

    /**
     * 文件上传接口
     * 落盘与四道校验统一交给 Service + UploadUtils，Controller 只负责收参
     */
    @PostMapping("/upload")
    public CmsAttachment upload(MultipartFile file,
                                Long articleId,
                                Long uploaderId,
                                @RequestParam(defaultValue = "0") Integer secretLevel) {
        CmsAttachment attachment = new CmsAttachment();
        attachment.setArticleId(articleId);
        attachment.setUploaderId(uploaderId);
        attachment.setSecretLevel(secretLevel);
        attachment.setDownloadCount(0L);
        attachment.setStatus(1);
        attachment.setDeleted(0);
        attachmentService.upload(file, attachment);
        return attachment;
    }

    /**
     * 根据id查询附件
     */
    @GetMapping("/{id}")
    public CmsAttachment getById(@PathVariable Long id) {
        return attachmentService.getById(id);
    }

    /**
     * 删除附件（逻辑删除）
     */
    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable Long id) {
        return attachmentService.removeById(id);
    }
}
