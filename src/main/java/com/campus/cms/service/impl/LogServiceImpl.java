package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.cms.common.PageResult;
import com.campus.cms.entity.SysOperationLog;
import com.campus.cms.exception.BusinessException;
import com.campus.cms.mapper.SysOperationLogMapper;
import com.campus.cms.service.LogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 操作日志查询实现。
 *
 * <p>四种条件：关键词（账号/操作/接口）、结果状态、操作人精确匹配、时间范围。
 * 时间只给日期时，结束时间补到当天 23:59:59，否则查不到当天的数据。
 */
@Service
public class LogServiceImpl implements LogService {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Autowired
    private SysOperationLogMapper logMapper;

    @Override
    public PageResult<SysOperationLog> page(int page, int size, String keyword, Integer status,
                                            String username, String startTime, String endTime) {
        Page<SysOperationLog> p = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 100));

        LambdaQueryWrapper<SysOperationLog> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SysOperationLog::getUsername, kw)
                    .or().like(SysOperationLog::getOperation, kw)
                    .or().like(SysOperationLog::getRequestUri, kw));
        }
        if (StringUtils.hasText(username)) {
            wrapper.eq(SysOperationLog::getUsername, username.trim());
        }
        if (status != null) {
            wrapper.eq(SysOperationLog::getStatus, status);
        }
        // 时间范围：只给日期时，起始取当天 00:00:00，结束取当天 23:59:59
        LocalDateTime from = parseTime(startTime, false);
        LocalDateTime to = parseTime(endTime, true);
        if (from != null) {
            wrapper.ge(SysOperationLog::getCreateTime, from);
        }
        if (to != null) {
            wrapper.le(SysOperationLog::getCreateTime, to);
        }
        wrapper.orderByDesc(SysOperationLog::getLogId);

        Page<SysOperationLog> result = logMapper.selectPage(p, wrapper);
        return new PageResult<>(result.getRecords(), result.getTotal(),
                result.getCurrent(), result.getSize(), result.getPages());
    }

    /**
     * 把前端传来的时间串解析成 LocalDateTime。
     *
     * <p>接受 {@code yyyy-MM-dd} 与 {@code yyyy-MM-dd HH:mm:ss} 两种格式；
     * 只给日期时，结束时间补到 23:59:59，否则"查某一天"会查不到当天的数据。
     */
    private LocalDateTime parseTime(String text, boolean endOfDay) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        String value = text.trim().replace('T', ' ');
        try {
            if (value.length() <= 10) {
                LocalDate date = LocalDate.parse(value, DATE);
                return endOfDay ? date.atTime(23, 59, 59) : date.atStartOfDay();
            }
            return LocalDateTime.parse(value, DATE_TIME);
        } catch (Exception e) {
            throw new BusinessException("时间格式不正确，应为 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss");
        }
    }
}
