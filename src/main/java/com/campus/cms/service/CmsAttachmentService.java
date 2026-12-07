package com.campus.cms.service;

import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.entity.CmsDownloadApply;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 附件管理服务（丙 · M5）。
 *
 * <p>覆盖：上传四道校验、MD5 秒传、密级管控、下载授权申请与审批、
 * 30 分钟时效授权、按天去重下载日志。
 */
public interface CmsAttachmentService {

    /**
     * 文件上传：四道校验 → MD5 秒传判定 → 落盘 → 入库。
     *
     * @return 完整的附件记录（秒传命中时返回命中的那条，否则返回新入库的那条），
     *         这样 Controller 可以直接把 id / storeName 回给前端
     */
    CmsAttachment upload(MultipartFile file, CmsAttachment attachment);

    /**
     * 保存附件元信息（新增）。
     */
    void save(CmsAttachment attachment);

    /**
     * 逻辑删除附件（全局配置了 deleted 字段，实际是置 1）。
     */
    boolean removeById(Long id);

    /**
     * 查询全部附件。
     */
    List<CmsAttachment> listAll();

    /**
     * 根据 id 查询附件。
     */
    CmsAttachment getById(Long id);

    /**
     * 下载前置校验：存在性、冻结、密级授权，通过后记录下载日志并累加下载次数。
     *
     * @param clientIp 客户端 IP，仅用于日志
     * @return 待下载的附件元信息（含相对路径）
     */
    CmsAttachment download(Long attachmentId, Long userId, String clientIp);

    /**
     * 提交机密附件下载授权申请。
     */
    void applyDownload(Long attachmentId, Long applicantId, String reason);

    /**
     * 审批下载授权申请。
     *
     * @param status 1 通过（同时写入 30 分钟有效期）/ 2 驳回
     */
    void auditApply(Long applyId, Long approverId, Integer status);

    /**
     * 查询申请单（供列表展示，status 可空）。
     */
    List<CmsDownloadApply> listApply(Integer status);

    /**
     * 校验是否可以直接下载（非密级 / 已在有效期内的授权）。
     */
    boolean checkDownloadPermission(Long attachmentId, Long userId);

    /**
     * 附件下载排行：按 download_count 倒序取前 N 条（仅统计正常状态且有下载记录的附件）。
     *
     * @param limit 条数，非法值回落到 5，最大 20
     */
    List<CmsAttachment> topDownloads(Integer limit);
}