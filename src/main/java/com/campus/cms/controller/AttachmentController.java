package com.campus.cms.controller;

import com.campus.cms.annotation.OperationLog;
import com.campus.cms.annotation.RequirePermission;
import com.campus.cms.common.PageResult;
import com.campus.cms.common.Result;
import com.campus.cms.dto.DownloadFile;
import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.entity.CmsDownloadApply;
import com.campus.cms.service.AttachmentService;
import com.campus.cms.util.UploadUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 附件管理（丙·M5）。
 */
@RestController
@RequestMapping("/api/attachments")
public class AttachmentController {

    private static final Logger log = LoggerFactory.getLogger(AttachmentController.class);

    @Autowired
    private AttachmentService attachmentService;

    /** 允许的后缀（前端文件选择框的 accept 属性） */
    @GetMapping("/allowed-extensions")
    public Result<Map<String, Object>> allowedExtensions() {
        Map<String, Object> data = new HashMap<>();
        data.put("list", UploadUtils.allowedList());
        data.put("text", UploadUtils.allowedExtensionText());
        return Result.ok(data);
    }

    /**
     * 上传附件。
     *
     * <p>用 multipart/form-data，字段名固定为 {@code file}。
     * 后端会再校验一次大小与类型 —— 前端 accept 只是体验优化，不能当安全边界。
     */
    @PostMapping("/upload")
    @RequirePermission("attachment:upload")
    @OperationLog("上传附件")
    public Result<Long> upload(@RequestParam("file") MultipartFile file,
                               @RequestParam(defaultValue = "0") Integer secretLevel,
                               @RequestParam(required = false) Long articleId) {
        return Result.ok("上传成功", attachmentService.upload(file, secretLevel, articleId));
    }

    /** 附件分页 */
    @GetMapping
    public Result<PageResult<CmsAttachment>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer secretLevel) {
        return Result.ok(attachmentService.page(page, size, keyword, secretLevel));
    }

    /** 下载量排行 */
    @GetMapping("/top")
    public Result<List<CmsAttachment>> top(@RequestParam(defaultValue = "5") int limit) {
        return Result.ok(attachmentService.topDownloaded(limit));
    }

    /**
     * 下载附件。
     *
     * <p>文件名用 RFC 5987 的 {@code filename*=UTF-8''} 方案：
     * 老写法 {@code filename="中文.pdf"} 在部分浏览器会乱码，
     * {@code filename*} 明确声明编码，中文名才能正确显示。
     */
    @GetMapping("/{attachmentId}/download")
    @OperationLog("下载附件")
    public void download(@PathVariable Long attachmentId,
                         HttpServletRequest request,
                         HttpServletResponse response) throws IOException {

        DownloadFile download = attachmentService.prepareDownload(attachmentId, clientIp(request));
        CmsAttachment attachment = download.getAttachment();

        String contentType = attachment.getContentType();
        response.setContentType(contentType == null || contentType.isEmpty()
                ? "application/octet-stream" : contentType);

        String encoded = URLEncoder.encode(attachment.getOriginName(), StandardCharsets.UTF_8.name())
                .replace("+", "%20");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);
        response.setContentLengthLong(Files.size(download.getPath()));

        Files.copy(download.getPath(), response.getOutputStream());
        response.getOutputStream().flush();
        log.debug("附件 {} 已发送给客户端", attachmentId);
    }

    /** 冻结 / 解冻 */
    @PutMapping("/{attachmentId}/status")
    @OperationLog("切换附件状态")
    public Result<Void> changeStatus(@PathVariable Long attachmentId, @RequestParam Integer status) {
        attachmentService.changeStatus(attachmentId, status);
        return Result.ok("状态已切换", null);
    }

    /** 删除附件（逻辑删除） */
    @DeleteMapping("/{attachmentId}")
    @OperationLog("删除附件")
    public Result<Void> delete(@PathVariable Long attachmentId) {
        attachmentService.delete(attachmentId);
        return Result.ok("已删除", null);
    }

    // ------------------------------------------------------------------
    // 下载授权
    // ------------------------------------------------------------------

    /** 申请下载机密附件 */
    @PostMapping("/{attachmentId}/apply")
    @OperationLog("申请下载授权")
    public Result<Long> apply(@PathVariable Long attachmentId, @RequestBody Map<String, String> body) {
        return Result.ok("申请已提交", attachmentService.applyDownload(attachmentId, body.get("reason")));
    }

    /** 授权申请分页 */
    @GetMapping("/applies")
    @RequirePermission("attachment:approve")
    public Result<PageResult<CmsDownloadApply>> applies(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer status) {
        return Result.ok(attachmentService.applyPage(page, size, status));
    }

    /** 审批通过（授予 30 分钟时效令牌） */
    @PutMapping("/applies/{applyId}/approve")
    @RequirePermission("attachment:approve")
    @OperationLog("下载授权通过")
    public Result<Void> approveApply(@PathVariable Long applyId) {
        attachmentService.approveApply(applyId);
        return Result.ok("已授权，30 分钟内有效", null);
    }

    /** 审批驳回 */
    @PutMapping("/applies/{applyId}/reject")
    @RequirePermission("attachment:approve")
    @OperationLog("下载授权驳回")
    public Result<Void> rejectApply(@PathVariable Long applyId,
                                    @RequestBody(required = false) Map<String, String> body) {
        attachmentService.rejectApply(applyId, body == null ? null : body.get("opinion"));
        return Result.ok("已驳回", null);
    }

    /**
     * 取真实客户端 IP。经过 Nginx 时 {@code getRemoteAddr()} 是代理地址，
     * 所以优先读 {@code X-Forwarded-For}。
     */
    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            int comma = forwarded.indexOf(',');
            return comma > 0 ? forwarded.substring(0, comma).trim() : forwarded.trim();
        }
        return request.getRemoteAddr();
    }
}
