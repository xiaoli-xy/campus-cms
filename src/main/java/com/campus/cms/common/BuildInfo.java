package com.campus.cms.common;

/**
 * 构建标识。
 *
 * <p>只有一个用途：给静态资源加版本号（{@code app.css?v=...}、{@code article.js?v=...}）。
 *
 * <p>值在 JVM 启动时生成，因此每次重启 Tomcat 都会变化，
 * 浏览器会把它当成新文件重新下载——这样改完前端代码只需要重启，
 * 不必反复提醒使用者「按 Ctrl + F5 清缓存」。
 */
public final class BuildInfo {

    /** 应用启动时间戳（毫秒），作为静态资源版本号 */
    public static final String VERSION = Long.toString(System.currentTimeMillis());

    private BuildInfo() {
    }
}
