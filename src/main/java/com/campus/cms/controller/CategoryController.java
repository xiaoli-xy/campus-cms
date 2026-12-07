package com.campus.cms.controller;

import com.campus.cms.annotation.OperationLog;
import com.campus.cms.annotation.RequirePermission;
import com.campus.cms.common.PageResult;
import com.campus.cms.common.Result;
import com.campus.cms.entity.CmsCategory;
import com.campus.cms.service.CategoryService;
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
 * 栏目管理（乙·M4 栏目分类管理）。
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    @Autowired
    private CategoryService categoryService;

    /** 分页列表（管理页用，平铺） */
    @GetMapping("/page")
    public Result<PageResult<CmsCategory>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String categoryName,
            @RequestParam(required = false) Integer status) {
        return Result.ok(categoryService.page(page, size, categoryName, status));
    }

    /** 全量树形结构（导航、级联下拉用），不限层级 */
    @GetMapping("/tree")
    public Result<List<CmsCategory>> tree() {
        return Result.ok(categoryService.tree());
    }

    /** 启用栏目平铺列表（文章编辑页的栏目下拉用） */
    @GetMapping("/enabled")
    public Result<List<CmsCategory>> enabled() {
        return Result.ok(categoryService.listEnabled());
    }

    /** 新增栏目 */
    @PostMapping
    @RequirePermission("category:add")
    @OperationLog("新增栏目")
    public Result<Long> create(@RequestBody CmsCategory category) {
        return Result.ok("新增成功", categoryService.create(category));
    }

    /** 修改栏目（含父级变更后的子树路径重算） */
    @PutMapping("/{categoryId}")
    @RequirePermission("category:edit")
    @OperationLog("修改栏目")
    public Result<Void> update(@PathVariable Long categoryId, @RequestBody CmsCategory category) {
        category.setCategoryId(categoryId);
        categoryService.update(category);
        return Result.ok("修改成功", null);
    }

    /** 删除栏目（有子栏目或关联文章时会被拒绝） */
    @DeleteMapping("/{categoryId}")
    @RequirePermission("category:delete")
    @OperationLog("删除栏目")
    public Result<Void> delete(@PathVariable Long categoryId) {
        categoryService.delete(categoryId);
        return Result.ok("删除成功", null);
    }

    /** 启用 / 停用切换 */
    @PutMapping("/{categoryId}/status")
    @RequirePermission("category:edit")
    @OperationLog("切换栏目状态")
    public Result<Void> toggleStatus(@PathVariable Long categoryId) {
        categoryService.toggleStatus(categoryId);
        return Result.ok("状态已切换", null);
    }

    /**
     * 同级上移 / 下移。
     *
     * <p>给页面上的 ↑ ↓ 按钮用，避免让用户直接填写排序号。
     */
    @PutMapping("/{categoryId}/move")
    @RequirePermission("category:edit")
    @OperationLog("调整栏目顺序")
    public Result<Void> move(@PathVariable Long categoryId,
                             @RequestParam(defaultValue = "up") String direction) {
        categoryService.move(categoryId, direction);
        return Result.ok("顺序已调整", null);
    }
}
