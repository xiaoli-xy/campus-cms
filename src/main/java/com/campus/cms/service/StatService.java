package com.campus.cms.service;

import java.util.Map;

/**
 * 统计看板服务（公共模块）。
 */
public interface StatService {

    /**
     * 首页看板数据：文章各状态数量、评论数、待处理举报、附件数、用户数、栏目数、我的待办。
     */
    Map<String, Object> overview();

    /**
     * 栏目分布：每个栏目下的文章数（一次 GROUP BY，不是 N 次 count）。
     */
    java.util.List<Map<String, Object>> categoryDistribution();

    /**
     * 近 N 天的发布趋势。
     *
     * <p>没有发布记录的日期也会补 0，保证前端画出来的柱子是连续的 N 天。
     *
     * @param days 天数，限定 3~30
     * @return 每项含 day（MM-dd）与 count
     */
    java.util.List<Map<String, Object>> publishTrend(int days);
    /**
     * 阅读量排行：已发布文章按浏览量倒序取前 N 条。
     */
    java.util.List<Map<String, Object>> topViewed(int limit);
}
