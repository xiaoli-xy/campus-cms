package com.campus.cms.controller;

import com.campus.cms.annotation.OperationLog;
import com.campus.cms.annotation.RequirePermission;
import com.campus.cms.common.PageResult;
import com.campus.cms.common.Result;
import com.campus.cms.common.ArticleStatus;
import com.campus.cms.context.UserContext;
import com.campus.cms.entity.CmsArticleFlow;
import com.campus.cms.entity.CmsAuditRecord;
import com.campus.cms.entity.CmsAuditTask;
import com.campus.cms.entity.CmsOfflineApply;
import com.campus.cms.service.AuditService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 审核与发布流转（乙·M3）。
 *
 * <p>待办列表是「任务驱动」的入口：审核人不是从文章列表点进去，
 * 而是在自己的待办里处理分配给他的任务
 */
@RestController
@RequestMapping("/api/audit")
public class AuditController {

    @Autowired
    private AuditService auditService;

    /** 我的待办列表 */
    @GetMapping("/tasks")
    public Result<List<CmsAuditTask>> myTasks() {
        return Result.ok(auditService.myTasks(UserContext.getUserId()));
    }

    /** 我的待办数量（首页红点） */
    @GetMapping("/tasks/count")
    public Result<Map<String, Object>> myTaskCount() {
        long count = auditService.myTaskCount(UserContext.getUserId());
        Map<String, Object> data = new HashMap<>();
        data.put("count", count);
        return Result.ok(data);
    }

    /** 审批通过（初审或终审，取决于任务节点） */
    @PutMapping("/tasks/{taskId}/approve")
    @RequirePermission("article:audit")
    @OperationLog("审批通过")
    public Result<Void> approve(@PathVariable Long taskId, @RequestBody(required = false) Map<String, String> body) {
        String opinion = body == null ? null : body.get("opinion");
        auditService.approve(taskId, opinion);
        return Result.ok("审批通过", null);
    }

    /** 审批驳回 */
    @PutMapping("/tasks/{taskId}/reject")
    @RequirePermission("article:audit")
    @OperationLog("审批驳回")
    public Result<Void> reject(@PathVariable Long taskId, @RequestBody(required = false) Map<String, String> body) {
        String opinion = body == null ? null : body.get("opinion");
        auditService.reject(taskId, opinion);
        return Result.ok("已驳回", null);
    }

    /** 某篇文章的审批记录 */
    @GetMapping("/records/{articleId}")
    public Result<List<CmsAuditRecord>> records(@PathVariable Long articleId) {
        return Result.ok(auditService.records(articleId));
    }

    /** 某篇文章的状态轨迹 */
    @GetMapping("/flows/{articleId}")
    public Result<List<CmsArticleFlow>> flows(@PathVariable Long articleId) {
        return Result.ok(auditService.flows(articleId));
    }

    /** 下线申请分页列表 */
    @GetMapping("/offline-applies")
    public Result<PageResult<CmsOfflineApply>> offlineApplies(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer status) {
        return Result.ok(auditService.offlinePage(page, size, status));
    }

    /** 下线申请通过 */
    @PutMapping("/offline-applies/{applyId}/approve")
    @RequirePermission("article:offline")
    @OperationLog("下线申请通过")
    public Result<Void> approveOffline(@PathVariable Long applyId,
                                      @RequestBody(required = false) Map<String, String> body) {
        auditService.approveOffline(applyId, body == null ? null : body.get("opinion"));
        return Result.ok("已通过，文章已下线", null);
    }

    /** 下线申请驳回 */
    @PutMapping("/offline-applies/{applyId}/reject")
    @RequirePermission("article:offline")
    @OperationLog("下线申请驳回")
    public Result<Void> rejectOffline(@PathVariable Long applyId,
                                     @RequestBody(required = false) Map<String, String> body) {
        auditService.rejectOffline(applyId, body == null ? null : body.get("opinion"));
        return Result.ok("已驳回", null);
    }

    /** 文章状态字典（前端渲染下拉与徽标用） */
    @GetMapping("/status-dict")
    public Result<List<Map<String, Object>>> statusDict() {
        List<Map<String, Object>> list = new java.util.ArrayList<>();
        for (int s = 0; s <= 5; s++) {
            Map<String, Object> item = new HashMap<>();
            item.put("code", s);
            item.put("name", ArticleStatus.name(s));
            list.add(item);
        }
        return Result.ok(list);
    }
}
