package com.campus.cms.service;

import com.campus.cms.common.PageResult;
import com.campus.cms.entity.SysOperationLog;

/**
 * 操作日志查询服务（公共模块）。
 *
 * <p>日志由 {@code OperationLogAspect} 自动写入，这里只负责查询。
 */
public interface LogService {

    /**
     * 日志分页。
     *
     * @param keyword   账号 / 操作描述 / 接口地址的模糊匹配
     * @param status    1 成功 / 0 失败，null 表示全部
     * @param username  按操作人精确筛选（null 或空表示不筛选）
     * @param startTime 起始时间，格式 {@code yyyy-MM-dd} 或 {@code yyyy-MM-dd HH:mm:ss}
     * @param endTime   结束时间，只给日期时按当天 23:59:59 处理
     */
    PageResult<SysOperationLog> page(int page, int size, String keyword, Integer status,
                                     String username, String startTime, String endTime);
}
