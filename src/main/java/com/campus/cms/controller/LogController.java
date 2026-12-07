package com.campus.cms.controller;

import com.campus.cms.annotation.RequirePermission;
import com.campus.cms.common.PageResult;
import com.campus.cms.common.Result;
import com.campus.cms.entity.SysOperationLog;
import com.campus.cms.service.LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 操作日志（公共模块）。
 *
 * <p>日志由 AOP 自动写入，这里只提供查询。只有拥有 {@code log:view}
 * 权限的账号（默认是 ADMIN）才能看，避免普通用户窥探他人在做什么。
 */
@RestController
@RequestMapping("/api/logs")
public class LogController {

    @Autowired
    private LogService logService;

    /**
     * 日志分页查询。
     *
     * <p>支持四类条件组合：关键词（账号 / 操作 / 接口）、结果状态、
     * 操作人精确匹配、时间范围。
     */
    @GetMapping
    @RequirePermission("log:view")
    public Result<PageResult<SysOperationLog>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "15") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        return Result.ok(logService.page(page, size, keyword, status, username, startTime, endTime));
    }
}
