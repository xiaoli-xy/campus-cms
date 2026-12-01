package com.campus.cms.controller;

import com.campus.cms.annotation.OperationLog;
import com.campus.cms.annotation.RequirePermission;
import com.campus.cms.common.PageResult;
import com.campus.cms.common.Result;
import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.service.AttachmentService;
import com.campus.cms.util.FileUploadUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.nio.file.Path;
import java.util.Map;

/**
 * 附件管理接口（丙 · M5）。
 *
 * <p>权限：上传需要 {@code attachment:upload}；下载授权审批需要
 * {@code attachment:approve}；列表 / 下载登录即可。
 */
@RestController
@RequestMapping("/api/attachments")
public class AttachmentController {

    @Autowired
    private AttachmentService attachmentService;

    @Autowired
    private FileUploadUtils uploadUtils;

    /** 附件分页检索 */
    @GetMapping("/page")
    public Result<PageResult<Map<String, Object>>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer secretLevel,
            @RequestParam(required = false) Integer status) {
        return Result.ok(attachmentService.page(page, size, keyword, secretLevel, status));
    }

    /** 我上传的附件 */
    @GetMapping("/mine")
    public Result<java.util.List<Map<String, Object>>> mine() {
        return Result.ok(attachmentService.listMine());
    }

    /**
     * 上传附件。
     *
     * <p>表单字段：file 文件、articleId 可空、secretLevel 0/1/2。
     */
    @PostMapping("/upload")
    @RequirePermission("attachment:upload")
    @OperationLog("上传附件")
    public Result<CmsAttachment> upload(@RequestParam("file") MultipartFile file,
                                        @RequestParam(required = false) Long articleId,
                                        @RequestParam(required = false, defaultValue = "0") Integer secretLevel) {
        return Result.ok(attachmentService.upload(file, articleId, secretLevel));
    }

    /** 提交机密附件下载授权申请 */
    @PostMapping("/{id}/apply")
    @OperationLog("申请附件下载授权")
    public Result<Void> apply(@PathVariable("id") Long id,
                              @RequestParam String reason) {
        attachmentService.applyDownload(id, reason);
        return Result.ok("申请已提交，等待审批", null);
    }

    /** 授权申请单分页（管理员 / 审批人查看） */
    @GetMapping("/applies")
    @RequirePermission("attachment:approve")
    public Result<PageResult<Map<String, Object>>> applies(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer status) {
        return Result.ok(attachmentService.applyPage(page, size, status));
    }

    /** 审批下载授权申请：pass=true 通过，false 驳回；通过时返回 30 分钟时效令牌 */
    @PutMapping("/applies/{applyId}/approve")
    @RequirePermission("attachment:approve")
    @OperationLog("审批附件下载授权")
    public Result<Map<String, Object>> approve(@PathVariable Long applyId,
                                               @RequestParam boolean pass,
                                               @RequestParam(required = false) String opinion) {
        String token = attachmentService.approveApply(applyId, pass, opinion);
        Map<String, Object> data = new java.util.HashMap<>();
        data.put("pass", pass);
        data.put("token", token);
        return Result.ok(pass ? "已通过，授权 30 分钟内有效" : "已驳回", data);
    }

    /**
     * 下载附件。
     *
     * <p>机密附件携带 {@code ?token=xxx}（审批通过后下发的时效令牌）；
     * 公开 / 内部附件直接下载。越权、冻结、过期由 Service 统一拦截。
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable("id") Long id,
                                           @RequestParam(required = false) String token,
                                           HttpServletRequest request) {
        AttachmentService.DownloadContext ctx = attachmentService.prepareDownload(id, token, request);
        CmsAttachment attachment = ctx.getAttachment();
        Path path = uploadUtils.resolveStoragePath(attachment.getFilePath());

        byte[] body;
        try {
            body = java.nio.file.Files.readAllBytes(path);
        } catch (Exception e) {
            throw new com.campus.cms.exception.BusinessException(404, "文件已缺失或被清理");
        }

        String contentType = ctx.getContentType() != null ? ctx.getContentType()
                : MediaType.APPLICATION_OCTET_STREAM_VALUE;
        String encoded = FileUploadUtils.encodeFileName(attachment.getOriginName());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(contentType));
        headers.set(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + encoded + "\"; filename*=UTF-8''" + encoded);
        headers.setContentLength(body.length);
        return ResponseEntity.ok().headers(headers).body(body);
    }

    /** 冻结 / 解冻附件（管理员） */
    @PutMapping("/{id}/freeze")
    @RequirePermission("attachment:approve")
    @OperationLog("冻结/解冻附件")
    public Result<Void> freeze(@PathVariable Long id, @RequestParam Integer status) {
        attachmentService.toggleStatus(id, status);
        return Result.ok();
    }

    /** 删除附件（逻辑删除；磁盘文件由定时任务或后续清理） */
    @DeleteMapping("/{id}")
    @RequirePermission("attachment:approve")
    @OperationLog("删除附件")
    public Result<Void> remove(@PathVariable Long id) {
        attachmentService.remove(id);
        return Result.ok();
    }
}
