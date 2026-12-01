package com.campus.cms.service;

import com.campus.cms.common.PageResult;
import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.entity.CmsDownloadApply;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

/**
 * 附件管理服务（丙 · M5）。
 *
 * <p>覆盖：上传四道校验、MD5 秒传、密级管控、下载授权申请与审批、
 * 30 分钟时效令牌、下载越权防护、按天去重下载日志。
 */
public interface AttachmentService {

    /**
     * 分页 + 多条件检索附件。
     */
    PageResult<Map<String, Object>> page(int page, int size, String keyword,
                                         Integer secretLevel, Integer status);

    /**
     * 上传附件：校验 → MD5 秒传判定 → 落盘 → 入库；入库失败回滚磁盘文件。
     *
     * @param articleId 可空，关联文章
     * @return 附件元信息（秒传时返回已有记录）
     */
    CmsAttachment upload(MultipartFile file, Long articleId, Integer secretLevel);

    /**
     * 提交机密附件下载授权申请。
     */
    void applyDownload(Long attachmentId, String reason);

    /**
     * 审批下载授权申请（审批人不能是申请人自己）。
     *
     * @param pass true 通过 / false 驳回
     * @return 通过时返回 30 分钟有效下载令牌；驳回返回 null
     */
    String approveApply(Long applyId, boolean pass, String opinion);

    /**
     * 授权申请单分页（含待审批列表）。
     */
    PageResult<Map<String, Object>> applyPage(int page, int size, Integer status);

    /**
     * 下载前置校验：密级判定、授权 / 令牌校验、冻结 / 删除校验。
     * 校验通过后返回待下载附件信息与响应头所需字段；同时记录按天去重日志并累加下载次数。
     *
     * @param token 可选，机密附件 30 分钟时效令牌；公开 / 内部附件可空
     */
    DownloadContext prepareDownload(Long attachmentId, String token, HttpServletRequest request);

    /**
     * 生成下载授权令牌（通过审批后下发给申请人，30 分钟有效）。
     */
    String issueToken(CmsDownloadApply apply);

    /** 下载上下文：供 Controller 写出文件流 */
    class DownloadContext {
        private final CmsAttachment attachment;
        private final String contentType;

        public DownloadContext(CmsAttachment attachment, String contentType) {
            this.attachment = attachment;
            this.contentType = contentType;
        }

        public CmsAttachment getAttachment() {
            return attachment;
        }

        public String getContentType() {
            return contentType;
        }
    }

    /** 按密级取中文名称 */
    static String secretName(Integer level) {
        if (level == null) {
            return "公开";
        }
        switch (level) {
            case 1:
                return "内部";
            case 2:
                return "机密";
            default:
                return "公开";
        }
    }

    /** 我的附件列表（普通用户只看自己上传的） */
    List<Map<String, Object>> listMine();

    /** 冻结 / 解冻附件：status=1 正常，0 冻结 */
    void toggleStatus(Long attachmentId, Integer status);

    /** 逻辑删除附件（磁盘文件由后续清理任务处理） */
    void remove(Long attachmentId);
}
