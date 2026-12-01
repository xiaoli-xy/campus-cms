package com.campus.cms.service.impl;

import com.campus.cms.service.AuditService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 审批服务实现骨架（乙 · M3）。
 *
 * <p>两级审批、回避原则、待办任务驱动等业务由乙在本类内完善；
 * 当前返回空列表，保证首页待办区域可渲染。
 */
@Service
public class AuditServiceImpl implements AuditService {

    @Override
    public List<Map<String, Object>> myTasks(Long userId) {
        return new ArrayList<>();
    }
}
