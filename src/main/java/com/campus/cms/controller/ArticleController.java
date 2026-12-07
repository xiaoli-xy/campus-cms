package com.campus.cms.controller;

import com.campus.cms.annotation.OperationLog;
import com.campus.cms.annotation.RequirePermission;
import com.campus.cms.common.PageResult;
import com.campus.cms.common.Result;
import com.campus.cms.entity.CmsArticle;
import com.campus.cms.entity.CmsArticleFlow;
import com.campus.cms.entity.CmsArticleVersion;
import com.campus.cms.service.ArticleService;
import com.campus.cms.service.AuditService;
import com.campus.cms.service.TagService;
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

import java.util.List;
import java.util.Map;

/**
 * 文章对外接口。
 *
 * <p>只做参数绑定与结果封装，业务规则全在 ArticleService 里。
 * <p>写操作都带 @RequirePermission 与 @OperationLog：前者控制能不能调，
 * 后者把这次调用记进操作日志。
 */
@RestController
@RequestMapping("/api/articles")
public class ArticleController {

    @Autowired
    private ArticleService articleService;

    @Autowired
    private AuditService auditService;

    @Autowired
    private TagService tagService;

    /**
     * 多条件分页查询。
     *
     * <p>示例：{@code /api/articles?page=1&size=5&keyword=竞赛&status=3&sortField=viewCount&asc=false}
     */
    @GetMapping
    public Result<PageResult<CmsArticle>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String sortField,
            @RequestParam(defaultValue = "false") boolean asc,
            @RequestParam(defaultValue = "false") boolean includeChildren) {
        return Result.ok(articleService.page(page, size, keyword, categoryId, status, sortField, asc, includeChildren));
    }

    /**
     * 文章详情（含栏目名、作者名、标签）。
     *
     * <p>这个接口给「详情」抽屉用，会累加浏览量——但只有已发布的文章才真正 +1。
     */
    @GetMapping("/{articleId}")
    public Result<CmsArticle> detail(@PathVariable Long articleId) {
        return Result.ok(articleService.detail(articleId, true));
    }

    /**
     * 编辑页取数：同样返回完整详情，但<b>不累加浏览量</b>。
     *
     * <p>作者改稿、审核人查稿都不是"浏览"，如果走 {@code /{id}} 会把浏览量刷高，
     * 所以编辑页单独用这个接口。
     */
    @GetMapping("/{articleId}/edit")
    public Result<CmsArticle> detailForEdit(@PathVariable Long articleId) {
        return Result.ok(articleService.detail(articleId, false));
    }

    /**
     * 新增文章。保存后状态是草稿，发布还要走提交审核与两级审批。
     */
    @PostMapping
    @RequirePermission("article:add")
    @OperationLog("新增文章")
    public Result<Long> create(@RequestBody CmsArticle article) {
        return Result.ok("已保存为草稿", articleService.create(article));
    }

    /**
     * 修改文章。
     *
     * <p>请求体里的 {@code version} 必须是读取时拿到的版本号，
     * 否则无法检测并发修改（会直接返回 409）。
     */
    @PutMapping("/{articleId}")
    @RequirePermission("article:edit")
    @OperationLog("修改文章")
    public Result<Void> update(@PathVariable Long articleId, @RequestBody CmsArticle article) {
        article.setArticleId(articleId);
        articleService.update(article);
        return Result.ok("修改成功", null);
    }

    /** 删除文章（逻辑删除） */
    @DeleteMapping("/{articleId}")
    @RequirePermission("article:delete")
    @OperationLog("删除文章")
    public Result<Void> delete(@PathVariable Long articleId) {
        articleService.delete(articleId);
        return Result.ok("删除成功", null);
    }

    /** 批量提交审核（作者可提交自己的稿件，数据权限由 Service 校验） */
    @PutMapping("/batch-submit")
    @RequirePermission("article:submit")
    @OperationLog("批量提交审核")
    public Result<Void> batchSubmit(@RequestBody List<Long> articleIds) {
        articleService.batchSubmit(articleIds);
        return Result.ok("已提交审核", null);
    }

    /** 批量下架（紧急下架，需 article:offline 权限） */
    @PutMapping("/batch-offline")
    @RequirePermission("article:offline")
    @OperationLog("批量下架")
    public Result<Void> batchOffline(@RequestBody List<Long> articleIds) {
        articleService.batchOffline(articleIds);
        return Result.ok("已下架", null);
    }

    /** 批量删除 */
    @DeleteMapping("/batch-delete")
    @RequirePermission("article:delete")
    @OperationLog("批量删除文章")
    public Result<Void> batchDelete(@RequestBody List<Long> articleIds) {
        articleService.batchDelete(articleIds);
        return Result.ok("已删除", null);
    }

    /**
     * 版本历史列表，按版本号从大到小排列。
     */
    @GetMapping("/{articleId}/versions")
    public Result<List<CmsArticleVersion>> versions(@PathVariable Long articleId) {
        return Result.ok(articleService.versions(articleId));
    }

    /**
     * 回滚到指定版本。回滚会生成新的一版，历史不会被删除。
     */
    @PutMapping("/{articleId}/rollback/{versionNo}")
    @RequirePermission("article:edit")
    @OperationLog("回滚文章版本")
    public Result<Void> rollback(@PathVariable Long articleId, @PathVariable Integer versionNo) {
        articleService.rollback(articleId, versionNo);
        return Result.ok("已回滚到版本 " + versionNo, null);
    }

    /** 状态流转轨迹 */
    @GetMapping("/{articleId}/flows")
    public Result<List<CmsArticleFlow>> flows(@PathVariable Long articleId) {
        return Result.ok(auditService.flows(articleId));
    }

    /**
     * 申请下线。已发布内容需要撤下时提交理由，等总编审批后才真正下线。
     */
    @PostMapping("/{articleId}/offline-apply")
    @OperationLog("申请下线")
    public Result<Long> applyOffline(@PathVariable Long articleId, @RequestBody Map<String, String> body) {
        return Result.ok("已提交下线申请", auditService.applyOffline(articleId, body.get("reason")));
    }

    /** 给文章绑定标签 */
    @PutMapping("/{articleId}/tags")
    @RequirePermission("article:edit")
    @OperationLog("绑定文章标签")
    public Result<Void> bindTags(@PathVariable Long articleId, @RequestBody List<Long> tagIds) {
        tagService.bindTags(articleId, tagIds);
        return Result.ok("标签已更新", null);
    }

    /** 某篇文章的标签 */
    @GetMapping("/{articleId}/tags")
    public Result<List<com.campus.cms.entity.CmsTag>> tags(@PathVariable Long articleId) {
        return Result.ok(tagService.tagsOfArticle(articleId));
    }
}
