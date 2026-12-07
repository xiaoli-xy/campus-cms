package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.entity.CmsDownloadApply;
import com.campus.cms.entity.CmsDownloadLog;
import com.campus.cms.exception.BusinessException;
import com.campus.cms.mapper.CmsAttachmentMapper;
import com.campus.cms.mapper.CmsDownloadApplyMapper;
import com.campus.cms.mapper.CmsDownloadLogMapper;
import com.campus.cms.service.CmsAttachmentService;
import com.campus.cms.util.UploadUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 附件管理服务实现（丙 · M5）。
 */
@Service
public class CmsAttachmentServiceImpl implements CmsAttachmentService {

    /** 机密授权有效期：30 分钟 */
    private static final long TOKEN_MINUTES = 30L;

    @Autowired
    private CmsAttachmentMapper attachmentMapper;
    @Autowired
    private CmsDownloadApplyMapper downloadApplyMapper;
    @Autowired
    private CmsDownloadLogMapper downloadLogMapper;

    /** 上传根目录，来自 jdbc.properties 的 file.upload-dir */
    @Value("${file.upload-dir}")
    private String savePath;

    @Override
    public CmsAttachment upload(MultipartFile file, CmsAttachment attachment) {
        // 1. 四道校验 + UUID 重命名（UploadUtils 内部完成）
        //    先算 MD5 再落盘，才能做到真正的秒传：命中就不写磁盘
        String originName = file.getOriginalFilename();
        String md5 = md5OfMultipart(file);

        // 秒传：MD5 相同 + 上传人相同，才允许复用已有记录（不跨用户复用，避免附件归属错乱）
        if (StringUtils.hasText(md5) && attachment.getUploaderId() != null) {
            CmsAttachment exists = attachmentMapper.selectOne(new LambdaQueryWrapper<CmsAttachment>()
                    .eq(CmsAttachment::getMd5, md5)
                    .eq(CmsAttachment::getUploaderId, attachment.getUploaderId())
                    .last("LIMIT 1"));
            if (exists != null) {
                // 只更新文章归属，磁盘不重复写入
                if (attachment.getArticleId() != null
                        && !attachment.getArticleId().equals(exists.getArticleId())) {
                    exists.setArticleId(attachment.getArticleId());
                    attachmentMapper.updateById(exists);
                }
                // 秒传命中：把已有记录整条返回，前端才有 id / storeName 可用
                return exists;
            }
        }

        // 2. 未命中，正常落盘
        String storeName = UploadUtils.upload(file, savePath);

        attachment.setOriginName(originName);
        attachment.setStoreName(storeName);
        attachment.setFilePath(storeName);
        attachment.setExt(extOf(originName));
        attachment.setFileSize(file.getSize());
        attachment.setContentType(file.getContentType());
        attachment.setMd5(md5);
        attachment.setCreateTime(LocalDateTime.now());
        attachmentMapper.insert(attachment);
        return attachment;
    }

    @Override
    public void save(CmsAttachment attachment) {
        attachmentMapper.insert(attachment);
    }

    @Override
    public boolean removeById(Long id) {
        // 全局配置了 logic-delete-field=deleted，这里实际执行的是逻辑删除
        return attachmentMapper.deleteById(id) > 0;
    }

    @Override
    public List<CmsAttachment> listAll() {
        return attachmentMapper.selectList(null);
    }

    @Override
    public CmsAttachment getById(Long id) {
        return attachmentMapper.selectById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CmsAttachment download(Long attachmentId, Long userId, String clientIp) {
        CmsAttachment attachment = requireAttachment(attachmentId);
        if (userId == null) {
            throw new BusinessException(401, "未登录，无法下载");
        }
        if (attachment.getStatus() != null && attachment.getStatus() == 0) {
            throw new BusinessException(403, "附件已冻结，不可下载");
        }
        if (!checkDownloadPermission(attachmentId, userId)) {
            throw new BusinessException(403, "该附件为机密级，需先申请并通过审批");
        }

        // 按天去重：同一天同一人对同一附件只记一条，下载次数只加一次
        Long todayCount = downloadLogMapper.selectCount(new LambdaQueryWrapper<CmsDownloadLog>()
                .eq(CmsDownloadLog::getAttachmentId, attachmentId)
                .eq(CmsDownloadLog::getUserId, userId)
                .eq(CmsDownloadLog::getLogDate, LocalDate.now()));
        if (todayCount == null || todayCount == 0) {
            CmsDownloadLog log = new CmsDownloadLog();
            log.setAttachmentId(attachmentId);
            log.setUserId(userId);
            log.setOriginName(attachment.getOriginName());
            log.setDownloadMode("SINGLE");
            log.setClientIp(clientIp);
            log.setLogDate(LocalDate.now());
            log.setCreateTime(LocalDateTime.now());
            downloadLogMapper.insert(log);

            attachment.setDownloadCount(
                    attachment.getDownloadCount() == null ? 1L : attachment.getDownloadCount() + 1);
            attachmentMapper.updateById(attachment);
        }
        return attachment;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyDownload(Long attachmentId, Long applicantId, String reason) {
        CmsAttachment attachment = requireAttachment(attachmentId);
        if (applicantId == null) {
            throw new BusinessException(401, "未登录，无法申请");
        }
        if (attachment.getSecretLevel() == null || attachment.getSecretLevel() != 2) {
            throw new BusinessException("该附件非机密级，无需申请下载授权");
        }
        if (!StringUtils.hasText(reason) || reason.trim().length() < 5) {
            throw new BusinessException("申请理由至少 5 个字符");
        }

        // 已有待审批单时不再重复提交
        Long pending = downloadApplyMapper.selectCount(new LambdaQueryWrapper<CmsDownloadApply>()
                .eq(CmsDownloadApply::getAttachmentId, attachmentId)
                .eq(CmsDownloadApply::getApplicantId, applicantId)
                .eq(CmsDownloadApply::getStatus, 0));
        if (pending != null && pending > 0) {
            throw new BusinessException("已提交过下载申请，请等待审批");
        }

        CmsDownloadApply apply = new CmsDownloadApply();
        apply.setAttachmentId(attachmentId);
        apply.setApplicantId(applicantId);
        apply.setReason(reason.trim());
        apply.setStatus(0);
        apply.setCreateTime(LocalDateTime.now());
        downloadApplyMapper.insert(apply);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditApply(Long applyId, Long approverId, Integer status) {
        if (status == null || (status != 1 && status != 2)) {
            throw new BusinessException("审批结果只能是 1（通过）或 2（驳回）");
        }
        CmsDownloadApply apply = downloadApplyMapper.selectById(applyId);
        if (apply == null) {
            throw new BusinessException(404, "申请单不存在");
        }
        if (apply.getStatus() != null && apply.getStatus() != 0) {
            throw new BusinessException("该申请单已处理");
        }
        // 回避原则：审批人不能是申请人自己
        if (approverId == null || approverId.equals(apply.getApplicantId())) {
            throw new BusinessException(403, "不能审批自己提交的下载申请");
        }

        apply.setApproverId(approverId);
        apply.setStatus(status);
        if (status == 1) {
            apply.setExpireTime(LocalDateTime.now().plusMinutes(TOKEN_MINUTES));
        }
        downloadApplyMapper.updateById(apply);
    }

    @Override
    public List<CmsDownloadApply> listApply(Integer status) {
        LambdaQueryWrapper<CmsDownloadApply> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(CmsDownloadApply::getStatus, status);
        }
        wrapper.orderByDesc(CmsDownloadApply::getApplyId);
        return downloadApplyMapper.selectList(wrapper);
    }

    @Override
    public boolean checkDownloadPermission(Long attachmentId, Long userId) {
        CmsAttachment attachment = requireAttachment(attachmentId);
        // 0 公开 / 1 内部：登录即可下载
        if (attachment.getSecretLevel() == null || attachment.getSecretLevel() < 2) {
            return true;
        }
        // 2 机密：必须有一条已通过且未过期的授权
        Long valid = downloadApplyMapper.selectCount(new LambdaQueryWrapper<CmsDownloadApply>()
                .eq(CmsDownloadApply::getAttachmentId, attachmentId)
                .eq(CmsDownloadApply::getApplicantId, userId)
                .eq(CmsDownloadApply::getStatus, 1)
                .gt(CmsDownloadApply::getExpireTime, LocalDateTime.now()));
        return valid != null && valid > 0;
    }

    @Override
    public List<CmsAttachment> topDownloads(Integer limit) {
        // 参数防呆：非法值给默认 5，上限 20，避免前端传个大数把整表刷出来
        int size = (limit == null || limit <= 0) ? 5 : Math.min(limit, 20);
        LambdaQueryWrapper<CmsAttachment> wrapper = new LambdaQueryWrapper<>();
        wrapper.gt(CmsAttachment::getDownloadCount, 0)
                .eq(CmsAttachment::getStatus, 1)
                .orderByDesc(CmsAttachment::getDownloadCount)
                // 次数相同时按主键升序，保证刷新页面顺序稳定
                .orderByAsc(CmsAttachment::getAttachmentId)
                .last("LIMIT " + size);
        return attachmentMapper.selectList(wrapper);
    }

    private CmsAttachment requireAttachment(Long attachmentId) {
        if (attachmentId == null) {
            throw new BusinessException("附件ID不能为空");
        }
        CmsAttachment attachment = attachmentMapper.selectById(attachmentId);
        if (attachment == null) {
            throw new BusinessException(404, "附件不存在或已删除");
        }
        return attachment;
    }

    /** 取小写扩展名（不含点） */
    private String extOf(String originName) {
        if (originName == null) {
            return "";
        }
        int dot = originName.lastIndexOf('.');
        return dot < 0 ? "" : originName.substring(dot + 1).toLowerCase();
    }

    /** 直接对上传流算 MD5，避免为了秒传先写一次磁盘 */
    private String md5OfMultipart(MultipartFile file) {
        try (java.io.InputStream is = file.getInputStream()) {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] buf = new byte[8192];
            int len;
            while ((len = is.read(buf)) != -1) {
                md.update(buf, 0, len);
            }
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            // MD5 只是去重优化，算不出来就退化成普通上传
            return null;
        }
    }

    /** 计算落盘文件的 MD5（备用） */
    private String md5OfFile(File file) {
        try (FileInputStream fis = new FileInputStream(file)) {
            MessageDigest md = MessageDigest.getInstance("MD5");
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
            return null;
        }
    }
}