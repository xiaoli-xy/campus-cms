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
     * @param keyword 账号或操作描述的模糊匹配
     */
    PageResult<SysOperationLog> page(int page, int size, String keyword, Integer status);
}
