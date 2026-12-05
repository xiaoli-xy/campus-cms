package com.campus.cms.controller;

import com.campus.cms.context.UserContext;
import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.entity.CmsDownloadApply;
import com.campus.cms.exception.BusinessException;
import com.campus.cms.service.CmsAttachmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/**
 * 附件接口（丙 · M5）。
 */
@RestController
@RequestMapping("/attachment")
public class CmsAttachmentController {

    @Autowired
    private CmsAttachmentService attachmentService;

    /** 上传根目录，用于下载时定位磁盘文件 */
    @Value("${file.upload-dir}")
    private String uploadDir;

    /**
     * 文件上传：四道校验 + MD5 秒传都由 Service 统一处理
     */
    @PostMapping("/upload")
    public CmsAttachment upload(MultipartFile file,
                                Long articleId,
                                Long uploaderId,
                                @RequestParam(defaultValue = "0") Integer secretLevel) {
        CmsAttachment attachment = new CmsAttachment();
        attachment.setArticleId(articleId);
        // 已登录就用登录态，避免前端随便传一个别人的 ID
        Long loginId = UserContext.getUserId();
        attachment.setUploaderId(loginId != null ? loginId : uploaderId);
        attachment.setSecretLevel(secretLevel);
        attachment.setDownloadCount(0L);
        attachment.setStatus(1);
        attachment.setDeleted(0);
        // Service 返回完整记录：秒传命中时是已有那条，否则是新入库那条
        return attachmentService.upload(file, attachment);
    }

    /**
     * 附件列表（前端页面用）。注意必须写在 /{id} 之前，路径写死成 list，
     * Spring 会优先匹配字面量路径，不会把 "list" 当成 id 去转 Long。
     */
    @GetMapping("/list")
    public List<CmsAttachment> list() {
        return attachmentService.listAll();
    }

    /**
     * 根据 id 查询附件元信息
     */
    @GetMapping("/{id}")
    public CmsAttachment getById(@PathVariable Long id) {
        return attachmentService.getById(id);
    }

    /**
     * 下载附件：密级 / 冻结 / 授权校验通过后写出文件流
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long id, HttpServletRequest request) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        CmsAttachment attachment = attachmentService.download(id, userId, clientIp(request));

        File target = new File(uploadDir, attachment.getStoreName());
        byte[] body;
        try {
            body = Files.readAllBytes(target.toPath());
        } catch (Exception e) {
            throw new BusinessException(404, "文件已缺失或被清理");
        }

        String contentType = attachment.getContentType() != null
                ? attachment.getContentType() : MediaType.APPLICATION_OCTET_STREAM_VALUE;
        String encoded = encodeFileName(attachment.getOriginName());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(contentType));
        headers.set(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + encoded + "\"; filename*=UTF-8''" + encoded);
        headers.setContentLength(body.length);
        return ResponseEntity.ok().headers(headers).body(body);
    }

    /**
     * 提交机密附件下载授权申请
     */
    @PostMapping("/{id}/apply")
    public String apply(@PathVariable Long id, @RequestParam String reason) {
        attachmentService.applyDownload(id, UserContext.getUserId(), reason);
        return "申请已提交，等待审批";
    }

    /**
     * 授权申请单列表（status 可空：0待审批 1通过 2驳回）
     */
    @GetMapping("/applies")
    public List<CmsDownloadApply> applies(@RequestParam(required = false) Integer status) {
        return attachmentService.listApply(status);
    }

    /**
     * 审批下载授权申请：status=1 通过（授权 30 分钟），status=2 驳回
     */
    @PutMapping("/applies/{applyId}")
    public String audit(@PathVariable Long applyId, @RequestParam Integer status) {
        attachmentService.auditApply(applyId, UserContext.getUserId(), status);
        return status == 1 ? "已通过，授权 30 分钟内有效" : "已驳回";
    }

    /**
     * 删除附件（逻辑删除）
     */
    @DeleteMapping("/{id}")
    public boolean delete(@PathVariable Long id) {
        return attachmentService.removeById(id);
    }

    /** 中文文件名编码：放进 Content-Disposition 才不会乱码 */
    private String encodeFileName(String originName) {
        String name = (originName == null || originName.isEmpty()) ? "attachment" : originName;
        try {
            return java.net.URLEncoder.encode(name, StandardCharsets.UTF_8.name())
                    .replaceAll("\\+", "%20");
        } catch (Exception e) {
            return name;
        }
    }

    /** 取客户端真实 IP，仅用于下载日志 */
    private String clientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isEmpty()) {
            int comma = ip.indexOf(',');
            return comma > 0 ? ip.substring(0, comma).trim() : ip.trim();
        }
        return request.getRemoteAddr();
    }
}