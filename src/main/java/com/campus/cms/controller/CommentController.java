package com.campus.cms.controller;

import com.campus.cms.annotation.OperationLog;
import com.campus.cms.annotation.RequirePermission;
import com.campus.cms.common.PageResult;
import com.campus.cms.common.Result;
import com.campus.cms.entity.CmsComment;
import com.campus.cms.entity.CmsCommentReport;
import com.campus.cms.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 评论与举报（甲·M2 评论互动管理）
 */
@RestController
@RequestMapping("/api")
public class CommentController {

    @Autowired
    private CommentService commentService;

    /** 某篇文章的评论列表 */
    @GetMapping("/comments")
    public Result<PageResult<CmsComment>> byArticle(
            @RequestParam Long articleId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(commentService.byArticle(articleId, page, size));
    }

    /** 管理端评论列表 */
    @GetMapping("/comments/admin")
    @RequirePermission("comment:manage")
    public Result<PageResult<CmsComment>> adminPage(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String keyword) {
        return Result.ok(commentService.adminPage(page, size, status, keyword));
    }

    /**
     * 发表评论。
     *
     * <p>请求体：{@code {"articleId":1,"content":"...","parentId":null}}
     */
    @PostMapping("/comments")
    @OperationLog("发表评论")
    public Result<Long> publish(@RequestBody Map<String, Object> body) {
        Long articleId = toLong(body.get("articleId"));
        String content = body.get("content") == null ? null : body.get("content").toString();
        Long parentId = toLong(body.get("parentId"));
        return Result.ok("评论成功", commentService.publish(articleId, content, parentId));
    }

    /** 删除自己的评论 */
    @DeleteMapping("/comments/{commentId}")
    @OperationLog("删除评论")
    public Result<Void> delete(@PathVariable Long commentId) {
        commentService.delete(commentId);
        return Result.ok("已删除", null);
    }

    /** 屏蔽评论（管理员） */
    @PutMapping("/comments/{commentId}/shield")
    @RequirePermission("comment:manage")
    @OperationLog("屏蔽评论")
    public Result<Void> shield(@PathVariable Long commentId) {
        commentService.shield(commentId);
        return Result.ok("已屏蔽", null);
    }

    /** 举报评论 */
    @PostMapping("/comments/{commentId}/report")
    @OperationLog("举报评论")
    public Result<Long> report(@PathVariable Long commentId, @RequestBody Map<String, String> body) {
        return Result.ok("举报已提交，我们会尽快处理", commentService.report(commentId, body.get("reason")));
    }

    // ------------------------------------------------------------------
    // 举报单
    // ------------------------------------------------------------------

    /** 举报单分页 */
    @GetMapping("/reports")
    @RequirePermission("report:handle")
    public Result<PageResult<CmsCommentReport>> reports(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer status) {
        return Result.ok(commentService.reportPage(page, size, status));
    }

    /**
     * 处置举报单。
     *
     * <p>请求体：{@code {"handleResult":2,"remark":"内容不实"}}
     * <br>handleResult：1 忽略、2 屏蔽评论、3 删除评论
     */
    @PutMapping("/reports/{reportId}/handle")
    @RequirePermission("report:handle")
    @OperationLog("处置评论举报")
    public Result<Void> handle(@PathVariable Long reportId, @RequestBody Map<String, Object> body) {
        Integer handleResult = body.get("handleResult") == null ? null
                : ((Number) body.get("handleResult")).intValue();
        String remark = body.get("remark") == null ? null : body.get("remark").toString();
        commentService.handleReport(reportId, handleResult, remark);
        return Result.ok("已处置", null);
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
