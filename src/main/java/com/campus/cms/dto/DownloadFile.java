package com.campus.cms.dto;

import com.campus.cms.entity.CmsAttachment;

import java.nio.file.Path;

/**
 * 下载准备结果（丙·M5）。
 *
 * <p>Service 只负责「校验 + 定位文件 + 记日志」，不直接写 HTTP 响应；
 * 真正的字节流输出交给 Controller。这样 Service 层不依赖 Servlet API，
 * 也更容易做单元测试。
 */
public class DownloadFile {

    /** 磁盘上的真实路径 */
    private final Path path;

    /** 附件元信息（用于取原始文件名） */
    private final CmsAttachment attachment;

    public DownloadFile(Path path, CmsAttachment attachment) {
        this.path = path;
        this.attachment = attachment;
    }

    public Path getPath() {
        return path;
    }

    public CmsAttachment getAttachment() {
        return attachment;
    }
}
