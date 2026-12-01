package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.cms.common.PageResult;
import com.campus.cms.entity.SysOperationLog;
import com.campus.cms.mapper.SysOperationLogMapper;
import com.campus.cms.service.LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 操作日志查询实现（公共模块）。
 */
@Service
public class LogServiceImpl implements LogService {

    @Autowired
    private SysOperationLogMapper logMapper;

    @Override
    public PageResult<SysOperationLog> page(int page, int size, String keyword, Integer status) {
        Page<SysOperationLog> p = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 100));

        LambdaQueryWrapper<SysOperationLog> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysOperationLog::getUsername, kw)
                    .or().like(SysOperationLog::getOperation, kw)
                    .or().like(SysOperationLog::getRequestUri, kw));
        }
        if (status != null) {
            wrapper.eq(SysOperationLog::getStatus, status);
        }
        wrapper.orderByDesc(SysOperationLog::getLogId);

        Page<SysOperationLog> result = logMapper.selectPage(p, wrapper);
        return new PageResult<>(result.getRecords(), result.getTotal(),
                result.getCurrent(), result.getSize(), result.getPages());
    }
}
