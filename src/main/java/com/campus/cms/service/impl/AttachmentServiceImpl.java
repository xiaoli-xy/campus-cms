package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.cms.common.PageResult;
import com.campus.cms.context.UserContext;
import com.campus.cms.dto.DownloadFile;
import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.entity.CmsDownloadApply;
import com.campus.cms.entity.CmsDownloadLog;
import com.campus.cms.exception.BusinessException;
import com.campus.cms.mapper.CmsAttachmentMapper;
import com.campus.cms.mapper.CmsDownloadApplyMapper;
import com.campus.cms.mapper.CmsDownloadLogMapper;
import com.campus.cms.mapper.SysUserMapper;
import com.campus.cms.service.AttachmentService;
import com.campus.cms.util.UploadUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 附件服务实现（丙·M5）。
 *
 * <p>密级语义：
 * <ul>
 *   <li><b>0 公开</b>：所有登录用户可下载</li>
 *   <li><b>1 内部</b>：仅上传者本人，或拥有 {@code attachment:approve} 权限的管理员</li>
 *   <li><b>2 机密</b>：必须持有有效的下载授权（30 分钟时效，且审批人 ≠ 申请人）</li>
 * </ul>
 */
@Service
public class AttachmentServiceImpl implements AttachmentService, InitializingBean {

    private static final Logger log = LoggerFactory.getLogger(AttachmentServiceImpl.class);

    public static final int LEVEL_PUBLIC = 0;
    public static final int LEVEL_INTERNAL = 1;
    public static final int LEVEL_SECRET = 2;

    /** 授权令牌有效期（分钟） */
    private static final int TOKEN_MINUTES = 30;

    private static final int STATUS_NORMAL = 1;

    @Value("${file.upload-dir}")
    private String uploadDir;

    @Value("${file.max-file-size}")
    private long maxFileSize;

    @Autowired
    private CmsAttachmentMapper attachmentMapper;

    @Autowired
    private CmsDownloadLogMapper downloadLogMapper;

    @Autowired
    private CmsDownloadApplyMapper applyMapper;

    @Autowired
    private SysUserMapper userMapper;

    /**
     * 启动时确保上传根目录存在。
     *
     * <p>不做这件事的话，第一次上传会以 {@code AccessDeniedException} 结束，
     * 用户只看到"文件保存失败"，很难定位是目录没建。
     * 这里提前建目录并把路径打进日志，运维一眼就能看出配置对不对。
     */
    @Override
    public void afterPropertiesSet() {
        try {
            Path root = java.nio.file.Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(root);
            log.info("附件上传根目录：{}（可写）", root);
        } catch (Exception e) {
            // 不阻断启动：目录不可写时只影响上传功能，其它模块仍可正常工作
            log.error("附件上传根目录不可用：{}，原因是 {}。请检查 jdbc.properties 的 file.upload-dir",
                    uploadDir, e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // 上传
    // ------------------------------------------------------------------

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long upload(MultipartFile file, Integer secretLevel, Long articleId) {
        Long uploaderId = currentUserId();
        String username = UserContext.getUsername();

        // ① 空文件
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的文件");
        }
        // ② 大小
        if (!UploadUtils.isAllowedSize(file.getSize(), maxFileSize)) {
            throw new BusinessException("文件大小需大于 0 且不超过 " + (maxFileSize / 1024 / 1024) + "MB");
        }
        // ③ 原始名与后缀白名单
        String originName = UploadUtils.safeFileName(file.getOriginalFilename());
        if (originName.isEmpty()) {
            throw new BusinessException("文件名不能为空");
        }
        if (originName.length() > 255) {
            throw new BusinessException("文件名过长，请重命名后再上传");
        }
        if (!UploadUtils.isAllowedExtension(originName)) {
            throw new BusinessException("只允许上传 " + UploadUtils.allowedExtensionText() + " 格式的文件");
        }

        // ④ 计算 MD5，用于秒传
        String md5 = md5Of(file);

        // 秒传：内容相同的文件只落盘一次
        CmsAttachment reused = attachmentMapper.selectOne(new LambdaQueryWrapper<CmsAttachment>()
                .eq(CmsAttachment::getMd5, md5)
                .eq(CmsAttachment::getDeleted, 0)
                .last("LIMIT 1"));

        String storeName;
        String relativePath;
        if (reused != null) {
            storeName = reused.getStoreName();
            relativePath = reused.getFilePath();
            log.info("命中秒传：md5={}，复用磁盘路径 {}", md5, relativePath);
        } else {
            LocalDateTime now = LocalDateTime.now();
            storeName = UploadUtils.buildStoreName(originName);
            relativePath = UploadUtils.buildRelativePath(username, now, storeName);

            Path target = UploadUtils.resolveSafely(uploadDir, relativePath);
            try {
                Files.createDirectories(target.getParent());
                file.transferTo(target.toFile());
            } catch (IOException e) {
                log.error("保存上传文件失败：{}", target, e);
                throw new BusinessException("文件保存失败，请稍后重试");
            }
        }

        // 入库；失败时把刚写的磁盘文件删掉，保证库与磁盘一致
        CmsAttachment attachment = new CmsAttachment();
        attachment.setOriginName(originName);
        attachment.setStoreName(storeName);
        attachment.setFilePath(relativePath);
        attachment.setExt(UploadUtils.getExtension(originName));
        attachment.setFileSize(file.getSize());
        attachment.setContentType(file.getContentType());
        attachment.setMd5(md5);
        attachment.setSecretLevel(secretLevel == null ? LEVEL_PUBLIC : secretLevel);
        attachment.setUploaderId(uploaderId);
        attachment.setArticleId(articleId);
        attachment.setDownloadCount(0);
        attachment.setStatus(STATUS_NORMAL);

        try {
            attachmentMapper.insert(attachment);
        } catch (RuntimeException e) {
            if (reused == null) {
                try {
                    Files.deleteIfExists(UploadUtils.resolveSafely(uploadDir, relativePath));
                } catch (Exception ignore) {
                    log.warn("回滚磁盘文件失败：{}", relativePath);
                }
            }
            throw e;
        }
        return attachment.getAttachmentId();
    }

    private String md5Of(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return DigestUtils.md5DigestAsHex(in);
        } catch (IOException e) {
            throw new BusinessException("读取上传文件失败");
        }
    }

    // ------------------------------------------------------------------
    // 查询
    // ------------------------------------------------------------------

    @Override
    public PageResult<CmsAttachment> page(int page, int size, String keyword, Integer secretLevel) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;

        List<CmsAttachment> records = attachmentMapper.selectPageList(keyword, secretLevel, offset, safeSize);
        long total = attachmentMapper.countPageList(keyword, secretLevel);
        long pages = (total + safeSize - 1) / safeSize;
        return new PageResult<>(records, total, safePage, safeSize, pages);
    }

    @Override
    public List<CmsAttachment> topDownloaded(int limit) {
        return attachmentMapper.selectTopDownloaded(Math.min(Math.max(limit, 1), 20));
    }

    // ------------------------------------------------------------------
    // 下载
    // ------------------------------------------------------------------

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DownloadFile prepareDownload(Long attachmentId, String clientIp) {
        Long userId = currentUserId();

        CmsAttachment attachment = attachmentMapper.selectById(attachmentId);
        if (attachment == null) {
            throw new BusinessException(404, "附件不存在或已删除");
        }
        if (attachment.getStatus() != null && attachment.getStatus() == 0) {
            throw new BusinessException("该附件已被冻结，暂时不能下载");
        }

        checkSecretLevel(attachment, userId);

        // 按数据库里的相对路径定位磁盘文件，绝不拼接用户输入
        Path path;
        try {
            path = UploadUtils.resolveSafely(uploadDir, attachment.getFilePath());
        } catch (IllegalArgumentException e) {
            log.warn("附件路径非法：id={}, path={}", attachmentId, attachment.getFilePath());
            throw new BusinessException("文件路径不合法");
        }
        if (!Files.isRegularFile(path)) {
            throw new BusinessException("文件已丢失，请联系管理员");
        }

        recordDownload(attachment, userId, clientIp);
        return new DownloadFile(path, attachment);
    }

    /**
     * 密级校验。
     */
    private void checkSecretLevel(CmsAttachment attachment, Long userId) {
        int level = attachment.getSecretLevel() == null ? LEVEL_PUBLIC : attachment.getSecretLevel();
        if (level == LEVEL_PUBLIC) {
            return;
        }

        boolean isUploader = userId.equals(attachment.getUploaderId());

        if (level == LEVEL_INTERNAL) {
            if (isUploader) {
                return;
            }
            // 内部件：管理员可下
            List<String> perms = userMapper.selectPermCodesByUserId(userId);
            if (perms != null && perms.contains("attachment:approve")) {
                return;
            }
            throw new BusinessException(403, "该附件为内部材料，仅上传者本人或管理员可下载");
        }

        // 机密件：必须持有有效授权
        if (isUploader) {
            return;
        }
        CmsDownloadApply apply = applyMapper.selectOne(new LambdaQueryWrapper<CmsDownloadApply>()
                .eq(CmsDownloadApply::getAttachmentId, attachment.getAttachmentId())
                .eq(CmsDownloadApply::getApplicantId, userId)
                .eq(CmsDownloadApply::getStatus, 1)
                .orderByDesc(CmsDownloadApply::getApplyId)
                .last("LIMIT 1"));
        if (apply == null) {
            throw new BusinessException(403, "该附件为机密级，需先申请下载授权");
        }
        if (apply.getExpireTime() == null || apply.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException(403, "下载授权已过期，请重新申请");
        }
    }

    /**
     * 记录下载日志，并按「同一人同一天同一附件」去重计数。
     *
     * <p>去重不是靠先查再插（并发下会漏），而是靠数据库唯一索引
     * {@code uk_dl_user_att_date}：插入成功才说明是当天首次下载，这时才 +1。
     */
    private void recordDownload(CmsAttachment attachment, Long userId, String clientIp) {
        CmsDownloadLog dl = new CmsDownloadLog();
        dl.setAttachmentId(attachment.getAttachmentId());
        dl.setUserId(userId);
        dl.setOriginName(attachment.getOriginName());
        dl.setDownloadMode("SINGLE");
        dl.setClientIp(clientIp);
        dl.setLogDate(LocalDate.now());

        try {
            downloadLogMapper.insert(dl);
            attachmentMapper.increaseDownloadCount(attachment.getAttachmentId());
        } catch (DuplicateKeyException e) {
            // 当天已下过，不重复计数，但文件照常返回
            log.debug("当日重复下载，跳过计数：user={}, attachment={}", userId, attachment.getAttachmentId());
        } catch (RuntimeException e) {
            // 日志失败不影响下载
            log.warn("记录下载日志失败：{}", e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // 管理
    // ------------------------------------------------------------------

    @Override
    public void changeStatus(Long attachmentId, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态值只能是 0 或 1");
        }
        CmsAttachment attachment = requireAttachment(attachmentId);
        checkOwnerOrAdmin(attachment);

        CmsAttachment patch = new CmsAttachment();
        patch.setAttachmentId(attachmentId);
        patch.setStatus(status);
        attachmentMapper.updateById(patch);
    }

    @Override
    public void delete(Long attachmentId) {
        CmsAttachment attachment = requireAttachment(attachmentId);
        checkOwnerOrAdmin(attachment);
        attachmentMapper.deleteById(attachmentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long applyDownload(Long attachmentId, String reason) {
        if (!StringUtils.hasText(reason)) {
            throw new BusinessException("请填写申请理由");
        }
        CmsAttachment attachment = requireAttachment(attachmentId);
        if (attachment.getSecretLevel() == null || attachment.getSecretLevel() != LEVEL_SECRET) {
            throw new BusinessException("该附件不是机密级，无需申请授权");
        }
        Long userId = currentUserId();
        if (userId.equals(attachment.getUploaderId())) {
            throw new BusinessException("这是你自己上传的附件，无需申请");
        }
        Long pending = applyMapper.selectCount(new LambdaQueryWrapper<CmsDownloadApply>()
                .eq(CmsDownloadApply::getAttachmentId, attachmentId)
                .eq(CmsDownloadApply::getApplicantId, userId)
                .in(CmsDownloadApply::getStatus, 0, 1));
        if (pending != null && pending > 0) {
            throw new BusinessException("你已有一条待审批或有效的授权，请勿重复申请");
        }

        CmsDownloadApply apply = new CmsDownloadApply();
        apply.setAttachmentId(attachmentId);
        apply.setApplicantId(userId);
        apply.setReason(reason.trim());
        apply.setStatus(0);
        applyMapper.insert(apply);
        return apply.getApplyId();
    }

    @Override
    public PageResult<CmsDownloadApply> applyPage(int page, int size, Integer status) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int offset = (safePage - 1) * safeSize;

        List<CmsDownloadApply> records = applyMapper.selectApplyList(status, offset, safeSize);
        long total = applyMapper.countApplyList(status);
        long pages = (total + safeSize - 1) / safeSize;
        return new PageResult<>(records, total, safePage, safeSize, pages);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approveApply(Long applyId) {
        CmsDownloadApply apply = loadPendingApply(applyId);
        Long approverId = currentUserId();

        // 回避原则：不能审批自己的申请
        if (approverId.equals(apply.getApplicantId())) {
            throw new BusinessException(403, "回避原则：不能审批自己提交的下载申请");
        }

        CmsDownloadApply patch = new CmsDownloadApply();
        patch.setApplyId(applyId);
        patch.setStatus(1);
        patch.setApproverId(approverId);
        patch.setExpireTime(LocalDateTime.now().plusMinutes(TOKEN_MINUTES));
        applyMapper.updateById(patch);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectApply(Long applyId, String opinion) {
        CmsDownloadApply apply = loadPendingApply(applyId);
        Long approverId = currentUserId();
        if (approverId.equals(apply.getApplicantId())) {
            throw new BusinessException(403, "回避原则：不能审批自己提交的下载申请");
        }
        CmsDownloadApply patch = new CmsDownloadApply();
        patch.setApplyId(applyId);
        patch.setStatus(2);
        patch.setApproverId(approverId);
        applyMapper.updateById(patch);
    }

    // ------------------------------------------------------------------
    // 内部工具
    // ------------------------------------------------------------------

    private Long currentUserId() {
        Long id = UserContext.getUserId();
        if (id == null) {
            throw new BusinessException(401, "登录状态已失效");
        }
        return id;
    }

    private CmsAttachment requireAttachment(Long attachmentId) {
        CmsAttachment attachment = attachmentMapper.selectById(attachmentId);
        if (attachment == null) {
            throw new BusinessException("附件不存在或已删除");
        }
        return attachment;
    }

    private CmsDownloadApply loadPendingApply(Long applyId) {
        CmsDownloadApply apply = applyMapper.selectById(applyId);
        if (apply == null) {
            throw new BusinessException("申请不存在");
        }
        if (apply.getStatus() == null || apply.getStatus() != 0) {
            throw new BusinessException("该申请已处理，请刷新后重试");
        }
        return apply;
    }

    private void checkOwnerOrAdmin(CmsAttachment attachment) {
        Long userId = currentUserId();
        if (userId.equals(attachment.getUploaderId())) {
            return;
        }
        List<String> perms = userMapper.selectPermCodesByUserId(userId);
        if (perms == null || !perms.contains("attachment:approve")) {
            throw new BusinessException(403, "只能操作自己上传的附件");
        }
    }
}
