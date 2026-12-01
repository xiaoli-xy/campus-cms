package com.campus.cms.service;

import java.util.List;
import java.util.Map;

/**
 * 审批服务（乙 · M3）。
 *
 * <p>本接口为编译骨架，两级审批、回避原则、待办驱动等实现由乙补充；
 * 此处仅声明 PageController 页面渲染所需方法签名。
 */
public interface AuditService {

    /** 当前用户的待办任务列表 */
    List<Map<String, Object>> myTasks(Long userId);
}
