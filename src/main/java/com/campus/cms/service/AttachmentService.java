package com.campus.cms.service;

import com.campus.cms.common.PageResult;
import com.campus.cms.dto.DownloadFile;
import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.entity.CmsDownloadApply;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 附件服务（丙·M5 附件管理）。
 *
 * <p>三个核心设计：
 * <ol>
 *   <li><b>上传四道校验</b>：大小、类型、原始名、路径穿越，全部在服务端完成</li>
 *   <li><b>MD5 秒传</b>：同内容文件只落盘一次，第二次直接复用磁盘路径</li>
 *   <li><b>密级授权</b>：机密附件必须持有时效令牌才能下载</li>
 * </ol>
 */
public interface AttachmentService {

    /**
     * 上传附件。
     *
     * @param secretLevel 密级：0 公开、1 内部（仅本人/管理员）、2 机密（需授权）
     * @param articleId   关联文章，可为 null
     * @return 新附件ID
     */
    Long upload(MultipartFile file, Integer secretLevel, Long articleId);

    /** 附件分页（含上传人、文章标题、密级名称） */
    PageResult<CmsAttachment> page(int page, int size, String keyword, Integer secretLevel);

    /**
     * 下载前的全部校验：存在性 → 冻结 → 密级授权 → 路径安全 → 记日志。
     *
     * @param clientIp 客户端IP，由 Controller 传入（Service 不依赖 Servlet API）
     */
    DownloadFile prepareDownload(Long attachmentId, String clientIp);

    /** 冻结 / 解冻（仅上传者本人或管理员） */
    void changeStatus(Long attachmentId, Integer status);

    /** 删除（逻辑删除，磁盘文件保留以便秒传复用） */
    void delete(Long attachmentId);

    /** 申请下载机密附件 */
    Long applyDownload(Long attachmentId, String reason);

    /** 授权申请分页 */
    PageResult<CmsDownloadApply> applyPage(int page, int size, Integer status);

    /** 审批通过：授予 30 分钟时效令牌 */
    void approveApply(Long applyId);

    /** 审批驳回 */
    void rejectApply(Long applyId, String opinion);

    /** 下载量排行（统计看板） */
    List<CmsAttachment> topDownloaded(int limit);
}
