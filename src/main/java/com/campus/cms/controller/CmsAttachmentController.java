package com.campus.cms.controller;

import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.service.CmsAttachmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/attachment")
public class CmsAttachmentController {

    @Value("${file.upload-dir}")
    private String uploadPath;

    @Autowired
    private CmsAttachmentService attachmentService;

    /**
     * 文件上传接口
     */
    @PostMapping("/upload")
    public CmsAttachment upload(MultipartFile file,
                                Long articleId,
                                Long uploaderId,
                                @RequestParam(defaultValue = "0") Integer secretLevel) throws NoSuchAlgorithmException, IOException {
        String originName = file.getOriginalFilename();
        if (originName == null || originName.isEmpty()) {
            throw new RuntimeException("文件名不能为空");
        }
        int dotIndex = originName.lastIndexOf(".");
        String ext = dotIndex > 0 ? originName.substring(dotIndex + 1) : "";
        String storeName = UUID.randomUUID().toString().replace("-", "") + "." + ext;

        File saveDir = new File(uploadPath);
        // 接收返回值消除警告
        boolean dirOk = saveDir.mkdirs();

        File dest = new File(saveDir, storeName);
        file.transferTo(dest);

        // MD5
        MessageDigest md = MessageDigest.getInstance("MD5");
        try (FileInputStream fis = new FileInputStream(dest)) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = fis.read(buf)) != -1) {
                md.update(buf, 0, len);
            }
        }
        byte[] digest = md.digest();
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) {
                sb.append("0");
            }
            sb.append(hex);
        }
        String md5 = sb.toString();
        String contentType = file.getContentType();

        CmsAttachment attachment = new CmsAttachment();
        attachment.setOriginName(originName);
        attachment.setStoreName(storeName);
        attachment.setFilePath(dest.getAbsolutePath());
        attachment.setExt(ext);
        attachment.setContentType(contentType);
        attachment.setMd5(md5);
        attachment.setSecretLevel(secretLevel);
        attachment.setUploaderId(uploaderId);
        attachment.setArticleId(articleId);
        attachment.setDownloadCount(0);
        attachment.setStatus(1);
        attachment.setCreateTime(LocalDateTime.now());
        attachment.setDeleted(0);

        attachmentService.save(attachment);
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
