package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.cms.common.PageResult;
import com.campus.cms.context.UserContext;
import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.entity.CmsDownloadApply;
import com.campus.cms.entity.CmsDownloadLog;
import com.campus.cms.entity.SysUser;
import com.campus.cms.exception.BusinessException;
import com.campus.cms.mapper.CmsArticleTagMapper;
import com.campus.cms.mapper.CmsAttachmentMapper;
import com.campus.cms.mapper.CmsDownloadApplyMapper;
import com.campus.cms.mapper.CmsDownloadLogMapper;
import com.campus.cms.service.AttachmentService;
import com.campus.cms.util.FileUploadUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 附件管理服务实现（丙 · M5）。
 */
@Service
public class AttachmentServiceImpl implements AttachmentService {

    private static final Logger log = LoggerFactory.getLogger(AttachmentServiceImpl.class);

    /** 机密授权令牌有效期：30 分钟 */
    private static final long TOKEN_MINUTES = 30L;
    /** 令牌在缓存中的存活键前缀（单机演示用内存 Map；生产应换 Redis） */
    private static final Map<String, CmsDownloadApply> TOKEN_STORE = new HashMap<>();

    @Autowired
    private CmsAttachmentMapper attachmentMapper;

    @Autowired
    private CmsDownloadLogMapper downloadLogMapper;

    @Autowired
    private CmsDownloadApplyMapper applyMapper;

    @Autowired
    private FileUploadUtils uploadUtils;

    @Override
    public PageResult<Map<String, Object>> page(int page, int size, String keyword,
                                                Integer secretLevel, Integer status) {
        long total = attachmentMapper.countAttachmentPage(keyword, secretLevel, status, null);
        Page<Map<String, Object>> p = new Page<>(Math.max(page, 1), Math.max(size, 1));
        List<Map<String, Object>> records = attachmentMapper.selectAttachmentPage(
                keyword, secretLevel, status, null);
        return new PageResult<>(records, total, p.getCurrent(), p.getSize(),
                (long) Math.ceil(total * 1.0 / p.getSize()));
    }

    @Override
    public List<Map<String, Object>> listMine() {
        Long userId = UserContext.getUserId();
        return attachmentMapper.selectAttachmentPage(null, null, null, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CmsAttachment upload(MultipartFile file, Long articleId, Integer secretLevel) {
        SysUser user = requireLogin();
        Integer level = secretLevel == null ? 0 : secretLevel;
        if (level < 0 || level > 2) {
            throw new BusinessException("非法密级");
        }

        // 先做校验与指纹，落盘前先查 MD5 秒传：同内容直接复用已有存储路径，不重复落盘
        FileUploadUtils.SavedFile saved = uploadUtils.store(file, user.getUsername());
        CmsAttachment exists = attachmentMapper.selectByMd5(saved.getMd5());
        if (exists != null) {
            // 秒传：复用元信息，仅记录本次归档关系（articleId 不同时更新关联）
            if (articleId != null && !articleId.equals(exists.getArticleId())) {
                exists.setArticleId(articleId);
                attachmentMapper.updateById(exists);
            }
            return exists;
        }

        CmsAttachment attachment = new CmsAttachment();
        attachment.setOriginName(saved.getOriginName());
        attachment.setStoreName(saved.getStoreName());
        attachment.setFilePath(saved.getRelativePath());
        attachment.setExt(saved.getExt());
        attachment.setFileSize(saved.getFileSize());
        attachment.setContentType(saved.getContentType());
        attachment.setMd5(saved.getMd5());
        attachment.setSecretLevel(level);
        attachment.setUploaderId(user.getUserId());
        attachment.setArticleId(articleId);
        attachment.setDownloadCount(0);
        attachment.setStatus(1);

        try {
            attachmentMapper.insert(attachment);
        } catch (RuntimeException e) {
            // 入库失败：手动删除刚落盘文件，防止孤儿文件占磁盘
            uploadUtils.deleteQuietly(saved.getRelativePath());
            throw e;
        }
        return attachment;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyDownload(Long attachmentId, String reason) {
        SysUser user = requireLogin();
        CmsAttachment attachment = requireAttachment(attachmentId);
        if (attachment.getSecretLevel() != 2) {
            throw new BusinessException("该附件非机密级，无需申请下载授权");
        }
        if (!StringUtils.hasText(reason) || reason.trim().length() < 5) {
            throw new BusinessException("申请理由至少 5 个字符");
        }

        // 同一用户对同一机密附件已有「待审批」单时，不重复提交
        Long pending = applyMapper.selectCount(new LambdaQueryWrapper<CmsDownloadApply>()
                .eq(CmsDownloadApply::getAttachmentId, attachmentId)
                .eq(CmsDownloadApply::getApplicantId, user.getUserId())
                .eq(CmsDownloadApply::getStatus, 0));
        if (pending != null && pending > 0) {
            throw new BusinessException("已提交过下载申请，请等待审批");
        }

        CmsDownloadApply apply = new CmsDownloadApply();
        apply.setAttachmentId(attachmentId);
        apply.setApplicantId(user.getUserId());
        apply.setReason(reason.trim());
        apply.setStatus(0);
        applyMapper.insert(apply);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String approveApply(Long applyId, boolean pass, String opinion) {
        SysUser approver = requireLogin();
        CmsDownloadApply apply = applyMapper.selectById(applyId);
        if (apply == null) {
            throw new BusinessException(404, "申请单不存在");
        }
        if (apply.getStatus() != 0) {
            throw new BusinessException("该申请单已处理");
        }
        // 回避原则：审批人不能是申请人自己
        if (approver.getUserId().equals(apply.getApplicantId())) {
            throw new BusinessException(403, "不能审批自己提交的下载申请");
        }

        apply.setApproverId(approver.getUserId());
        String token = null;
        if (pass) {
            apply.setStatus(1);
            apply.setExpireTime(LocalDateTime.now().plusMinutes(TOKEN_MINUTES));
            applyMapper.updateById(apply);
            // 生成 30 分钟有效下载令牌，回传给审批人转发给申请人
            token = issueToken(apply);
        } else {
            apply.setStatus(2);
            applyMapper.updateById(apply);
            // 驳回时把意见记到 reason 后段（本表无独立意见字段，复用 reason 追加）
            if (StringUtils.hasText(opinion)) {
                apply.setReason(apply.getReason() + "｜驳回意见：" + opinion.trim());
                applyMapper.updateById(apply);
            }
        }
        return token;
    }

    @Override
    public PageResult<Map<String, Object>> applyPage(int page, int size, Integer status) {
        Long total = applyMapper.countApplyPage(status, null);
        Page<Map<String, Object>> p = new Page<>(Math.max(page, 1), Math.max(size, 1));
        List<Map<String, Object>> records = applyMapper.selectApplyPage(status, null);
        return new PageResult<>(records, total, p.getCurrent(), p.getSize(),
                (long) Math.ceil(total * 1.0 / p.getSize()));
    }

    @Override
    public DownloadContext prepareDownload(Long attachmentId, String token, HttpServletRequest request) {
        SysUser user = requireLogin();
        CmsAttachment attachment = requireAttachment(attachmentId);

        if (attachment.getStatus() == null || attachment.getStatus() == 0) {
            throw new BusinessException(403, "附件已冻结，不可下载");
        }

        // 密级判定：0 公开（登录即可）/ 1 内部（登录可下）/ 2 机密（需有效授权或令牌）
        if (attachment.getSecretLevel() == 2) {
            boolean authorized = false;
            // 1) 令牌方式：校验令牌存在、未过期、且属于该附件与该用户
            if (StringUtils.hasText(token)) {
                CmsDownloadApply apply = TOKEN_STORE.get(token);
                if (apply != null && apply.getAttachmentId().equals(attachmentId)
                        && apply.getApplicantId().equals(user.getUserId())
                        && apply.getExpireTime() != null
                        && apply.getExpireTime().isAfter(LocalDateTime.now())) {
                    authorized = true;
                }
            }
            // 2) 申请单方式：库里存在已通过且未过期的授权
            if (!authorized) {
                CmsDownloadApply valid = applyMapper.selectValidApply(attachmentId, user.getUserId());
                if (valid != null && valid.getExpireTime() != null
                        && valid.getExpireTime().isAfter(LocalDateTime.now())) {
                    authorized = true;
                }
            }
            if (!authorized) {
                throw new BusinessException(403, "该附件为机密级，需先申请下载授权");
            }
        }

        // 记录按天去重日志：同一天同一人同一附件只记一条，下载次数累加一次
        Long todayCount = downloadLogMapper.selectCount(new LambdaQueryWrapper<CmsDownloadLog>()
                .eq(CmsDownloadLog::getAttachmentId, attachmentId)
                .eq(CmsDownloadLog::getUserId, user.getUserId())
                .eq(CmsDownloadLog::getLogDate, LocalDate.now()));
        boolean firstToday = todayCount == null || todayCount == 0;
        if (firstToday) {
            CmsDownloadLog logEntry = new CmsDownloadLog();
            logEntry.setAttachmentId(attachmentId);
            logEntry.setUserId(user.getUserId());
            logEntry.setOriginName(attachment.getOriginName());
            logEntry.setDownloadMode("SINGLE");
            logEntry.setClientIp(clientIp(request));
            logEntry.setLogDate(LocalDate.now());
            downloadLogMapper.insert(logEntry);

            attachment.setDownloadCount((attachment.getDownloadCount() == null ? 0 : attachment.getDownloadCount()) + 1);
            attachmentMapper.updateById(attachment);
        }

        return new DownloadContext(attachment, attachment.getContentType());
    }

    @Override
    public String issueToken(CmsDownloadApply apply) {
        String token = UUID.randomUUID().toString().replace("-", "");
        TOKEN_STORE.put(token, apply);
        return token;
    }

    @Override
    public void toggleStatus(Long attachmentId, Integer status) {
        CmsAttachment attachment = requireAttachment(attachmentId);
        attachment.setStatus(status == 1 ? 1 : 0);
        attachmentMapper.updateById(attachment);
    }

    @Override
    public void remove(Long attachmentId) {
        CmsAttachment attachment = requireAttachment(attachmentId);
        // 逻辑删除：置 deleted=1，磁盘文件暂保留，避免误删后无法追溯
        attachmentMapper.deleteById(attachmentId);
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

    private SysUser requireLogin() {
        SysUser user = UserContext.get();
        if (user == null) {
            throw new BusinessException(401, "未登录，无法操作");
        }
        return user;
    }

    private String clientIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String ip = request.getHeader("X-Forwarded-For");
        if (!StringUtils.hasText(ip)) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }

    /** 下载文件名编码：兼容中文文件名（RFC 5987 + ISO-8859-1 双写） */
    public static String encodeFileName(String originName) {
        String name = StringUtils.hasText(originName) ? originName : "attachment";
        try {
            String utf8 = java.net.URLEncoder.encode(name, StandardCharsets.UTF_8.name())
                    .replaceAll("\\+", "%20");
            return "UTF-8''" + utf8;
        } catch (Exception e) {
            return name;
        }
    }
}
