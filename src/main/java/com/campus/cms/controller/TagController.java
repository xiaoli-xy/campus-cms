package com.campus.cms.controller;

import com.campus.cms.annotation.OperationLog;
import com.campus.cms.annotation.RequirePermission;
import com.campus.cms.common.PageResult;
import com.campus.cms.common.Result;
import com.campus.cms.entity.CmsTag;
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
 * 标签与内容检索接口（丙 · M6）。
 *
 * <p>检索接口登录即可用；标签的增删改需要 {@code tag:manage} 权限。
 */
@RestController
@RequestMapping("/api/tags")
public class TagController {

    @Autowired
    private TagService tagService;

    /** 标签分页管理 */
    @GetMapping("/page")
    @RequirePermission("tag:manage")
    public Result<PageResult<CmsTag>> page(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int size,
                                           @RequestParam(required = false) String keyword) {
        return Result.ok(tagService.page(page, size, keyword));
    }

    /** 全部启用标签（下拉 / 多选用，登录即可） */
    @GetMapping
    public Result<List<CmsTag>> list() {
        return Result.ok(tagService.listAll());
    }

    /** 标签云（按引用次数加权） */
    @GetMapping("/cloud")
    public Result<List<Map<String, Object>>> cloud() {
        return Result.ok(tagService.cloud());
    }

    /** 新建标签 */
    @PostMapping
    @RequirePermission("tag:manage")
    @OperationLog("新建标签")
    public Result<Void> create(@RequestBody Map<String, String> body) {
        tagService.create(body.get("tagName"), body.get("tagColor"));
        return Result.ok();
    }

    /** 修改标签名 / 颜色 */
    @PutMapping("/{id}")
    @RequirePermission("tag:manage")
    @OperationLog("修改标签")
    public Result<Void> update(@PathVariable Long id, @RequestBody Map<String, String> body) {
        tagService.update(id, body.get("tagName"), body.get("tagColor"));
        return Result.ok();
    }

    /** 停用 / 启用标签 */
    @PutMapping("/{id}/status")
    @RequirePermission("tag:manage")
    @OperationLog("停用/启用标签")
    public Result<Void> toggle(@PathVariable Long id) {
        tagService.toggleStatus(id);
        return Result.ok();
    }

    /** 删除标签 */
    @DeleteMapping("/{id}")
    @RequirePermission("tag:manage")
    @OperationLog("删除标签")
    public Result<Void> delete(@PathVariable Long id) {
        tagService.delete(id);
        return Result.ok();
    }

    /** 给文章批量打标（全量覆盖：传入本次勾选的标签ID集合） */
    @PutMapping("/articles/{articleId}/bind")
    @OperationLog("文章打标")
    public Result<Void> bind(@PathVariable Long articleId,
                              @RequestBody Map<String, List<Long>> body) {
        tagService.bindArticleTags(articleId, body.get("tagIds"));
        return Result.ok();
    }

    /** 解绑文章与某标签 */
    @DeleteMapping("/articles/{articleId}/tags/{tagId}")
    @OperationLog("解除文章标签")
    public Result<Void> unbind(@PathVariable Long articleId, @PathVariable Long tagId) {
        tagService.unbind(articleId, tagId);
        return Result.ok();
    }

    /** 查某篇文章已绑定的标签ID */
    @GetMapping("/articles/{articleId}")
    public Result<List<Long>> ofArticle(@PathVariable Long articleId) {
        return Result.ok(tagService.tagIdsOfArticle(articleId));
    }

    /**
     * 综合检索：关键词 + 标签 + 栏目，只返回已发布文章。
     */
    @GetMapping("/search")
    public Result<PageResult<Map<String, Object>>> search(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long tagId,
            @RequestParam(required = false) Long categoryId) {
        return Result.ok(tagService.search(page, size, keyword, tagId, categoryId));
    }
}
