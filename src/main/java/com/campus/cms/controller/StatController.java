package com.campus.cms.controller;

import com.campus.cms.annotation.RequirePermission;
import com.campus.cms.common.Result;
import com.campus.cms.service.StatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 首页统计接口。
 *
 * <p>四组数据：汇总数字、栏目分布、发布趋势、阅读量排行。
 * 前三个用一次聚合查询完成，避免页面打开时发几十条 SQL。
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

    /**
     * 阅读量排行，取已发布文章按浏览量倒序的前 N 条。
     */
    @GetMapping("/top-viewed")
    public Result<List<Map<String, Object>>> topViewed(
            @RequestParam(defaultValue = "5") int limit) {
        return Result.ok(statService.topViewed(limit));
    }
    /**
     * 近 N 天的发布量，按日期聚合，缺失的日期由 Service 补 0。
     */
    @GetMapping("/publish-trend")
    public Result<List<Map<String, Object>>> publishTrend(
            @RequestParam(defaultValue = "7") int days) {
        return Result.ok(statService.publishTrend(days));
    }
}
