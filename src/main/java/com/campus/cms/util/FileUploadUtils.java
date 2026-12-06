package com.campus.cms.util;

import com.campus.cms.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 附件上传校验与落盘工具（丙 · M5）。
 *
 * <p>四道校验全部在服务端兜底：
 * <ol>
 *   <li><b>大小校验</b>：超过 {@code file.max-file-size} 拒绝；</li>
 *   <li><b>类型校验</b>：扩展名白名单 + MIME 双重判断，可执行文件（.exe/.jsp/.js 等）一律拒绝；</li>
 *   <li><b>UUID 重命名</b>：磁盘存储名用 UUID，原始文件名只存库回显，杜绝同名覆盖与中文名落盘；</li>
 *   <li><b>路径穿越防护</b>：{@code normalize()} 后 {@code startsWith()} 双重校验，
 *       拼接出的最终路径必须仍位于上传根目录之内。</li>
 * </ol>
 *
 * <p>上传根目录来自 {@code jdbc.properties}，代码里不写死绝对路径。
 */
@Component
public class FileUploadUtils {

    private static final Logger log = LoggerFactory.getLogger(FileUploadUtils.class);

    /** 允许的扩展名白名单（小写，不含点） */
    private static final Set<String> ALLOWED_EXT = new HashSet<>(Arrays.asList(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "jpg", "jpeg", "png", "gif", "zip", "txt", "csv"));

    /** 拒绝的危险 MIME（可执行 / 脚本 / 网页） */
    private static final Set<String> BLOCKED_MIME = new HashSet<>(Arrays.asList(
            "application/x-executable", "application/x-dosexec",
            "application/x-sh", "application/javascript", "text/javascript",
            "text/html", "application/xhtml+xml"));

    @Value("${file.upload-dir}")
    private String uploadDir;

    @Value("${file.max-file-size:10485760}")
    private long maxFileSize;

    /**
     * 校验并保存上传文件。
     *
     * @param file     前端上传的文件
     * @param username 当前登录账号（用于分目录，不含任何用户输入拼接风险）
     * @return 保存结果：存储名、相对路径、扩展名、大小、MIME、MD5
     * @throws BusinessException 任一道校验不通过
     */
    public SavedFile store(MultipartFile file, String username) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }

        // 第一道：大小
        if (file.getSize() > maxFileSize) {
            throw new BusinessException("文件大小超过上限（" + (maxFileSize / 1024 / 1024) + "MB）");
        }

        String originName = StringUtils.hasText(file.getOriginalFilename())
                ? file.getOriginalFilename() : "unnamed";
        String ext = extractExt(originName);

        // 第二道：类型（扩展名白名单 + MIME 黑名单）
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BusinessException("不允许上传「." + ext + "」类型的文件");
        }
        String contentType = file.getContentType();
        if (contentType != null && BLOCKED_MIME.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new BusinessException("文件类型被安全策略禁止");
        }

        // 第三道：UUID 重命名
        String storeName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String monthPath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String safeUser = sanitizePathSegment(username == null ? "anonymous" : username);
        String relativePath = safeUser + "/" + monthPath + "/" + storeName;

        // 第四道：路径穿越防护，先 normalize 再校验是否仍在根目录内
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = root.resolve(relativePath).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException("非法文件路径，已拒绝");
        }

        String md5 = md5Hex(file);

        try {
            Files.createDirectories(target.getParent());
            Files.write(target, file.getBytes());
        } catch (IOException e) {
            log.error("文件落盘失败：{}", target, e);
            throw new BusinessException("文件保存失败，请稍后重试");
        }

        SavedFile saved = new SavedFile();
        saved.originName = originName;
        saved.storeName = storeName;
        saved.relativePath = relativePath;
        saved.ext = ext;
        saved.fileSize = file.getSize();
        saved.contentType = contentType;
        saved.md5 = md5;
        return saved;
    }

    /** 计算文件 MD5 十六进制（32 位小写），用于秒传去重 */
    public String md5Hex(MultipartFile file) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] bytes = digest.digest(file.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException | IOException e) {
            throw new BusinessException("文件指纹计算失败");
        }
    }

    /**
     * 下载文件名编码：兼容中文文件名（RFC 5987 + ISO-8859-1 双写）。
     * 返回可直接放入 {@code Content-Disposition} 的 filename* 值。
     */
    public static String encodeFileName(String originName) {
        String name = StringUtils.hasText(originName) ? originName : "attachment";
        try {
            String utf8 = java.net.URLEncoder.encode(name, StandardCharsets.UTF_8.name())
                    .replaceAll("\\+", "%20");
            return utf8;
        } catch (Exception e) {
            return name;
        }
    }

    /** 删除磁盘文件（入库失败回滚、逻辑删除时调用；文件不存在时静默跳过） */
    public void deleteQuietly(String relativePath) {
        if (!StringUtils.hasText(relativePath)) {
            return;
        }
        try {
            Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
            Path target = root.resolve(relativePath).normalize();
            if (!target.startsWith(root)) {
                return;
            }
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("删除磁盘文件失败：{}", relativePath, e);
        }
    }

    /** 解析上传文件对应的磁盘绝对路径（下载用，同样做穿越校验） */
    public Path resolveStoragePath(String relativePath) {
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = root.resolve(relativePath).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException("非法文件路径，已拒绝");
        }
        return target;
    }

    private String extractExt(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /** 路径段清洗：只保留字母数字下划线中文，其余替换为下划线，防止目录分隔符注入 */
    private String sanitizePathSegment(String segment) {
        return segment.replaceAll("[^\\w\\u4e00-\\u9fa5-]", "_");
    }

    /** 上传结果载体 */
    public static class SavedFile {
        private String originName;
        private String storeName;
        private String relativePath;
        private String ext;
        private long fileSize;
        private String contentType;
        private String md5;

        public String getOriginName() {
            return originName;
        }

        public String getStoreName() {
            return storeName;
        }

        public String getRelativePath() {
            return relativePath;
        }

        public String getExt() {
            return ext;
        }

        public long getFileSize() {
            return fileSize;
        }

        public String getContentType() {
            return contentType;
        }

        public String getMd5() {
            return md5;
        }
    }
}
