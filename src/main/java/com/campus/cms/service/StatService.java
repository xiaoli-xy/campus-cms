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
}
