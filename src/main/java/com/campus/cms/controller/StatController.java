package com.campus.cms.controller;

import com.campus.cms.annotation.RequirePermission;
import com.campus.cms.common.Result;
import com.campus.cms.service.StatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 首页统计看板（公共模块）。
 */
@RestController
@RequestMapping("/api/stats")
public class StatController {

    @Autowired
    private StatService statService;

    /** 看板汇总数字 */
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.ok(statService.overview());
    }

    /** 栏目文章分布 */
    @GetMapping("/category-distribution")
    public Result<List<Map<String, Object>>> categoryDistribution() {
        return Result.ok(statService.categoryDistribution());
    }
}
