package com.campus.cms.common;

/**
 * 构建标识，只有一个用途：给静态资源加版本号。
 *
 * <p>值取 JVM 启动时间戳，每次重启都不同。浏览器把它当成新文件重新下载，
 * 这样改完前端代码只需重启，不用再提醒使用者清缓存。
 */
public final class BuildInfo {

    /** 应用启动时间戳（毫秒），作为静态资源版本号 */
    public static final String VERSION = Long.toString(System.currentTimeMillis());

    private BuildInfo() {
    }
}
