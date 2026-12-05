package com.campus.cms.service.impl;

import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.entity.CmsDownloadApply;
import com.campus.cms.entity.CmsDownloadLog;
import com.campus.cms.mapper.CmsAttachmentMapper;
import com.campus.cms.mapper.CmsDownloadApplyMapper;
import com.campus.cms.mapper.CmsDownloadLogMapper;
import com.campus.cms.service.CmsAttachmentService;
import com.campus.cms.util.UploadUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Date;
import java.util.List;

@Service
public class CmsAttachmentServiceImpl implements CmsAttachmentService {

    @Autowired
    private CmsAttachmentMapper attachmentMapper;
    @Autowired
    private CmsDownloadApplyMapper downloadApplyMapper;
    @Autowired
    private CmsDownloadLogMapper downloadLogMapper;

    // 配置文件中配置的文件保存目录（jdbc.properties 里的 file.upload-dir）
    @Value("${file.upload-dir}")
    private String savePath;

    @Override
    public String upload(MultipartFile file, CmsAttachment attachment) {
        // 走 UploadUtils：非空 / 大小 / 后缀白名单 / MIME 四道校验 + UUID 重命名
        String storeName = UploadUtils.upload(file, savePath);

        String originName = file.getOriginalFilename();
        attachment.setOriginName(originName);
        attachment.setStoreName(storeName);
        attachment.setFilePath(storeName);
        attachment.setExt(extOf(originName));
        attachment.setFileSize(file.getSize());
        attachment.setContentType(file.getContentType());
        attachment.setMd5(md5Of(new java.io.File(savePath, storeName)));
        attachment.setCreateTime(java.time.LocalDateTime.now());
        attachmentMapper.insert(attachment);
        return storeName;
    }

    /** 取小写扩展名（不含点） */
    private String extOf(String originName) {
        if (originName == null) {
            return "";
        }
        int dot = originName.lastIndexOf('.');
        return dot < 0 ? "" : originName.substring(dot + 1).toLowerCase();
    }

    /** 计算落盘文件的 MD5（32 位小写），用于秒传去重 */
    private String md5Of(java.io.File file) {
        try (java.io.FileInputStream fis = new java.io.FileInputStream(file)) {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            byte[] buf = new byte[8192];
            int len;
            while ((len = fis.read(buf)) != -1) {
                md.update(buf, 0, len);
            }
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            // MD5 只是去重优化，算不出来不影响上传本身
            return null;
        }
    }

    @Override
    public void save(CmsAttachment attachment) {
        attachmentMapper.insert(attachment);
    }

    @Override
    public boolean removeById(Long id) {
        // @TableLogic 生效，这里实际是逻辑删除：deleted 置 1
        return attachmentMapper.deleteById(id) > 0;
    }

    @Override
    public List<CmsAttachment> listAll() {
        // 查询全部
        return attachmentMapper.selectList(null);
    }

    @Override
    public CmsAttachment getById(Long id) {
        return attachmentMapper.selectById(id);
    }


    @Override
    public void applyDownload(CmsDownloadApply apply) {
        apply.setApplyStatus(0);
        apply.setCreateTime(new Date());
        downloadApplyMapper.insert(apply);
    }

    @Override
    public void auditApply(CmsDownloadApply apply) {
        CmsDownloadApply old = downloadApplyMapper.selectById(apply.getApplyId());
        old.setApplyStatus(apply.getApplyStatus());
        old.setAuditUserId(apply.getAuditUserId());
        old.setAuditTime(new Date());
        downloadApplyMapper.update(old);
    }

    @Override
    public void recordLog(CmsDownloadLog log) {
        log.setDownloadTime(new Date());
        downloadLogMapper.insert(log);
    }

    @Override
    public boolean checkDownloadPermission(Long attachmentId, Long userId) {
        CmsAttachment att = attachmentMapper.selectById(attachmentId);
        // 非密级文件直接放行
        if (att.getSecretLevel() == 0) {
            return true;
        }
        // 密级文件：查询该用户有没有已通过的申请
        List<CmsDownloadApply> allApply = downloadApplyMapper.selectAll();
        return allApply.stream()
                .anyMatch(a -> a.getAttachmentId().equals(attachmentId)
                        && a.getApplyUserId().equals(userId)
                        && a.getApplyStatus() == 1);
    }
}
