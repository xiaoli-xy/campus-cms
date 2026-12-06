package com.campus.cms.controller;

import com.campus.cms.common.PageResult;
import com.campus.cms.common.Result;
import com.campus.cms.entity.CmsArticle;
import com.campus.cms.service.ArticleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 内容检索（丙·M6 标签与内容检索）。
 *
 * <p>只返回「已发布」的文章：草稿、审批中、已下线的内容不通过检索页暴露，
 * 这条限制写在 SQL 里而不是前端过滤。
 */
@RestController
@RequestMapping("/api/search")
public class SearchController {

    @Autowired
    private ArticleService articleService;

    @GetMapping
    public Result<PageResult<CmsArticle>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(articleService.search(keyword, page, size));
    }
}
