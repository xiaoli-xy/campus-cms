package com.campus.cms.util;

import com.campus.cms.exception.BusinessException;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * 上传工具类：四道校验 + UUID重命名
 * 校验项：文件非空、文件大小、后缀白名单、mime类型
 */
public class UploadUtils {

    // 允许的后缀
    private static final List<String> ALLOW_SUFFIX = Arrays.asList("jpg", "png", "jpeg", "pdf", "doc", "docx");
    // 最大 10MB
    private static final long MAX_SIZE = 10 * 1024 * 1024;

    /**
     * 上传主方法
     * @param file 上传文件
     * @param savePath 服务器存储目录物理路径
     * @return 新文件名（UUID+后缀）
     */
    public static String upload(MultipartFile file, String savePath) {
        // ========== 第1道校验：文件不为空 ==========
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "上传文件不能为空");
        }

        // ========== 第2道校验：文件大小 ==========
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException(400, "文件不能超过10MB");
        }

        // 原始文件名
        String originalName = file.getOriginalFilename();
        assert originalName != null;
        String suffix = originalName.substring(originalName.lastIndexOf(".") + 1).toLowerCase();

        // ========== 第3道校验：后缀白名单 ==========
        if (!ALLOW_SUFFIX.contains(suffix)) {
            throw new BusinessException(400, "不支持该文件类型，允许：" + ALLOW_SUFFIX);
        }

        // ========== 第4道校验：MIME类型 ==========
        String contentType = file.getContentType();
        if (contentType == null || contentType.contains("exe") || contentType.contains("script")) {
            throw new BusinessException(400, "非法文件类型");
        }

        // UUID重命名，防止重名覆盖
        String newFileName = UUID.randomUUID() + "." + suffix;
        File target = new File(savePath, newFileName);

        // 目录不存在自动创建
        if (!target.getParentFile().exists()) {
            target.getParentFile().mkdirs();
        }

        try {
            file.transferTo(target);
        } catch (IOException e) {
            throw new BusinessException(500, "文件保存失败：" + e.getMessage());
        }
        return newFileName;
    }
}

