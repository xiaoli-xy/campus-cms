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

    // 配置文件中配置的文件保存目录
    @Value("${upload.save.path}")
    private String savePath;

    @Override
    public String upload(MultipartFile file, CmsAttachment attachment) {
        String fileName = UploadUtils.upload(file, savePath);
        attachment.setFilePath(fileName);
        attachment.setUploadTime(new Date());
        attachmentMapper.insert(attachment);
        return fileName;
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
