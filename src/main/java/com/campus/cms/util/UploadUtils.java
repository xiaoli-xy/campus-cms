package com.campus.cms.util;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 上传工具（丙·M5 附件管理）。
 *
 * <p>只做纯计算，不碰磁盘也不碰数据库，便于单独测试。
 * 三条安全规则都在这里：
 * <ol>
 *   <li>后缀白名单（不能只信前端）</li>
 *   <li>大小上限（不能只信前端）</li>
 *   <li>落盘文件名由服务端 UUID 生成（用户原始名只进数据库）</li>
 * </ol>
 */
public final class UploadUtils {

    /** 允许上传的后缀（小写、不含点） */
    public static final Set<String> ALLOWED_EXTENSIONS = Collections.unmodifiableSet(
            new HashSet<>(Arrays.asList(
                    "pdf", "jpg", "jpeg", "png", "gif", "webp",
                    "doc", "docx", "xls", "xlsx", "ppt", "pptx", "zip")));

    private UploadUtils() {
    }

    /**
     * 从原始文件名取扩展名：小写、不含点；没有扩展名返回空串。
     * 同时去掉浏览器可能带上的路径（如 {@code C:\fakepath\a.pdf}）。
     */
    public static String getExtension(String originalFilename) {
        if (originalFilename == null) {
            return "";
        }
        String name = originalFilename.trim();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /** 只取文件名部分，去掉客户端传来的路径 */
    public static String safeFileName(String originalFilename) {
        if (originalFilename == null) {
            return "";
        }
        String name = originalFilename.trim();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        return slash >= 0 ? name.substring(slash + 1) : name;
    }

    /** 后缀是否在白名单内 */
    public static boolean isAllowedExtension(String originalFilename) {
        return ALLOWED_EXTENSIONS.contains(getExtension(originalFilename));
    }

    /** 大小是否合法：大于 0 且不超过上限 */
    public static boolean isAllowedSize(long fileSize, long maxBytes) {
        return fileSize > 0 && fileSize <= maxBytes;
    }

    /**
     * 生成磁盘存储名：UUID + 原扩展名。
     *
     * <p>为什么不能直接用用户上传的文件名：
     * 同名文件会互相覆盖；文件名里的 {@code ../} 可能造成路径穿越；
     * 中文名在部分文件系统上还可能乱码。
     */
    public static String buildStoreName(String originalFilename) {
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String ext = getExtension(originalFilename);
        return ext.isEmpty() ? uuid : uuid + "." + ext;
    }

    /**
     * 拼装相对路径：{@code 用户名/yyyy/MM/存储名}。
     *
     * <p>按日期分目录，避免单目录堆积几十万个文件导致 {@code list()} 变慢。
     * 只拼相对路径，绝对根目录由配置项 {@code file.upload-dir} 决定。
     */
    public static String buildRelativePath(String username, java.time.LocalDateTime time, String storeName) {
        String month = String.format("%04d/%02d", time.getYear(), time.getMonthValue());
        String user = (username == null || username.trim().isEmpty()) ? "anonymous" : username.trim();
        return user + "/" + month + "/" + storeName;
    }

    /**
     * 把相对路径解析成绝对路径，并做路径穿越校验。
     *
     * <p>{@code normalize()} 会把 {@code a/../../b} 化简成 {@code ../b}，
     * 再用 {@code startsWith(root)} 判断是否还在根目录内。
     * 少任何一步都可能读到系统文件。
     */
    public static Path resolveSafely(String uploadDir, String relativePath) {
        Path root = java.nio.file.Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = root.resolve(relativePath).normalize();
        if (!target.startsWith(root)) {
            throw new IllegalArgumentException("文件路径不合法");
        }
        return target;
    }

    /** 白名单后缀的展示文案 */
    public static String allowedExtensionText() {
        return String.join(" / ", new java.util.TreeSet<>(ALLOWED_EXTENSIONS));
    }

    /** 全部允许后缀（前端 accept 属性用） */
    public static List<String> allowedList() {
        return new java.util.ArrayList<>(new java.util.TreeSet<>(ALLOWED_EXTENSIONS));
    }
}
