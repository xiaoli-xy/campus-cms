package com.campus.cms.controller;

import com.campus.cms.common.Result;
import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.service.CmsAttachmentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 首页看板：附件下载排行（丙 · M5 / 公共模块）。
 *
 * <p>前端 index.js 调用 {@code GET /api/attachments/top?limit=5}，
 * 只用到 {@code originName} 与 {@code downloadCount}，这里按该契约返回。
 *
 * <p>之所以单独建一个控制器而不是塞进 {@link CmsAttachmentController}：
 * 后者整体挂在 {@code /attachment} 下，而看板接口的路径由前端约定为
 * {@code /api/attachments/**}，混在一起会把所有附件接口同时暴露两遍。
 */
@RestController
@RequestMapping("/api/attachments")
public class AttachmentRankController {

    @Autowired
    private CmsAttachmentService attachmentService;

    /**
     * 下载排行：按下载次数倒序，仅返回正常状态且有下载记录的附件。
     *
     * @param limit 条数，缺省 5，服务层会限制在 1~20
     */
    @GetMapping("/top")
    public Result<List<Map<String, Object>>> top(@RequestParam(defaultValue = "5") Integer limit) {
        List<CmsAttachment> list = attachmentService.topDownloads(limit);
        List<Map<String, Object>> data = new ArrayList<>();
        if (list != null) {
            for (CmsAttachment a : list) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("attachmentId", a.getAttachmentId());
                row.put("originName", a.getOriginName());
                row.put("ext", a.getExt());
                row.put("fileSize", a.getFileSize());
                row.put("secretLevel", a.getSecretLevel());
                row.put("downloadCount", a.getDownloadCount());
                data.add(row);
            }
        }
        return Result.ok(data);
    }
}