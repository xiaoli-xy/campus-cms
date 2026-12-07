package com.campus.cms.controller;

import com.campus.cms.annotation.OperationLog;
import com.campus.cms.annotation.RequirePermission;
import com.campus.cms.common.Result;
import com.campus.cms.entity.CmsTag;
import com.campus.cms.service.ArticleService;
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

/**
 * 标签管理（丙·M6 标签与内容检索）。
 */
@RestController
@RequestMapping("/api/tags")
public class TagController {

    @Autowired
    private TagService tagService;

    @Autowired
    private ArticleService articleService;

    /** 全部启用标签（按引用次数倒序） */
    @GetMapping
    public Result<List<CmsTag>> list() {
        return Result.ok(tagService.listAll());
    }

    /**
     * 标签云：只返回被引用过的标签，前端按 useCount 映射字号。
     */
    @GetMapping("/cloud")
    public Result<List<CmsTag>> cloud() {
        return Result.ok(tagService.cloud());
    }

    @PostMapping
    @RequirePermission({"tag:manage", "article:add"})
    @OperationLog("新增标签")
    public Result<Long> create(@RequestBody CmsTag tag) {
        return Result.ok("已添加", tagService.create(tag));
    }

    @PutMapping("/{tagId}")
    @RequirePermission("tag:manage")
    @OperationLog("修改标签")
    public Result<Void> update(@PathVariable Long tagId, @RequestBody CmsTag tag) {
        tag.setTagId(tagId);
        tagService.update(tag);
        return Result.ok("已修改", null);
    }

    @DeleteMapping("/{tagId}")
    @RequirePermission("tag:manage")
    @OperationLog("删除标签")
    public Result<Void> delete(@PathVariable Long tagId) {
        tagService.delete(tagId);
        return Result.ok("已删除", null);
    }

    /** 某个标签下的已发布文章 */
    @GetMapping("/{tagId}/articles")
    public Result<com.campus.cms.common.PageResult<com.campus.cms.entity.CmsArticle>> articles(
            @PathVariable Long tagId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(articleService.byTag(tagId, page, size));
    }
}
