package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.cms.common.ArticleStatus;
import com.campus.cms.context.UserContext;
import com.campus.cms.entity.CmsArticle;
import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.entity.CmsCategory;
import com.campus.cms.entity.CmsComment;
import com.campus.cms.entity.CmsCommentReport;
import com.campus.cms.entity.SysUser;
import com.campus.cms.mapper.CmsArticleMapper;
import com.campus.cms.mapper.CmsAttachmentMapper;
import com.campus.cms.mapper.CmsAuditTaskMapper;
import com.campus.cms.mapper.CmsCategoryMapper;
import com.campus.cms.mapper.CmsCommentMapper;
import com.campus.cms.mapper.CmsCommentReportMapper;
import com.campus.cms.mapper.SysUserMapper;
import com.campus.cms.service.StatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计看板实现。
 *
 * <p>所有计数都用一次聚合查询完成：文章各状态一次 GROUP BY，
 * 栏目分布一次 GROUP BY，其余用 count。避免页面打开时发几十条 SQL。
 */
@Service
public class StatServiceImpl implements StatService {

    @Autowired
    private CmsArticleMapper articleMapper;

    @Autowired
    private CmsCommentMapper commentMapper;

    @Autowired
    private CmsCommentReportMapper reportMapper;

    @Autowired
    private CmsAttachmentMapper attachmentMapper;

    @Autowired
    private CmsCategoryMapper categoryMapper;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private CmsAuditTaskMapper taskMapper;
    /**
     * 看板汇总数字。
     *
     * <p>文章各状态用一次 GROUP BY 拿到全部计数，再在内存里拆成各个指标；
     * 评论、举报、附件、栏目、用户各查一次 count；我的待办按当前用户查。
     */

    @Override
    public Map<String, Object> overview() {
        Map<String, Object> data = new HashMap<>();

        // 文章各状态：一次 GROUP BY
        long total = 0;
        long pending = 0;
        long reviewing = 0;
        long published = 0;
        Map<Integer, Long> statusCount = new HashMap<>();
        // 一次 GROUP BY 拿到全部状态的计数，避免为每个状态各查一次
        for (Map<String, Object> row : articleMapper.countGroupByStatus()) {
            Object s = row.get("status");
            Object c = row.get("cnt");
            if (s instanceof Number && c instanceof Number) {
                int code = ((Number) s).intValue();
                long count = ((Number) c).longValue();
                statusCount.put(code, count);
                total += count;
                if (code == ArticleStatus.PENDING) {
                    pending = count;
                } else if (code == ArticleStatus.REVIEWING) {
                    reviewing = count;
                } else if (code == ArticleStatus.PUBLISHED) {
                    published = count;
                }
            }
        }

        data.put("articleTotal", total);
        data.put("articlePending", pending);
        data.put("articleReviewing", reviewing);
        data.put("articlePublished", published);
        data.put("articleRejected", statusCount.getOrDefault(ArticleStatus.REJECTED, 0L));
        data.put("articleDraft", statusCount.getOrDefault(ArticleStatus.DRAFT, 0L));
        data.put("articleOffline", statusCount.getOrDefault(ArticleStatus.OFFLINE, 0L));

        data.put("commentTotal", commentMapper.selectCount(
                new LambdaQueryWrapper<CmsComment>().eq(CmsComment::getStatus, 1)));
        data.put("reportPending", reportMapper.selectCount(
                new LambdaQueryWrapper<CmsCommentReport>().eq(CmsCommentReport::getStatus, 0)));
        data.put("attachmentTotal", attachmentMapper.selectCount(
                new LambdaQueryWrapper<CmsAttachment>()));
        data.put("categoryTotal", categoryMapper.selectCount(
                new LambdaQueryWrapper<CmsCategory>()));
        data.put("userTotal", userMapper.selectCount(new LambdaQueryWrapper<SysUser>()));

        Long userId = UserContext.getUserId();
        data.put("myPendingTasks", userId == null ? 0L : taskMapper.countMyTasks(userId, roleFilterFor(userId)));

        return data;
    }
    /**
     * 栏目文章分布。先一次查出栏目到文章数的映射，再补上栏目名，没有文章的栏目补 0。
     */

    @Override
    public List<Map<String, Object>> categoryDistribution() {
        // 一次查出 栏目ID → 文章数，再补上栏目名；没有文章的栏目补 0
        Map<Long, Long> countMap = new HashMap<>();
        for (Map<String, Object> row : articleMapper.countGroupByCategory()) {
            Object id = row.get("categoryId");
            Object cnt = row.get("cnt");
            if (id instanceof Number && cnt instanceof Number) {
                countMap.put(((Number) id).longValue(), ((Number) cnt).longValue());
            }
        }

        List<CmsCategory> categories = categoryMapper.selectList(
                new LambdaQueryWrapper<CmsCategory>().orderByAsc(CmsCategory::getSortNo));
        List<Map<String, Object>> result = new ArrayList<>();
        for (CmsCategory category : categories) {
            Map<String, Object> item = new HashMap<>();
            item.put("categoryId", category.getCategoryId());
            item.put("categoryName", category.getCategoryName());
            item.put("count", countMap.getOrDefault(category.getCategoryId(), 0L));
            result.add(item);
        }
        return result;
    }
    /**
     * 阅读量排行。只统计已发布文章，按浏览量倒序取前 N 条。
     */

    @Override
    public List<Map<String, Object>> topViewed(int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 20);
        List<Map<String, Object>> result = new ArrayList<>();
        for (CmsArticle a : articleMapper.selectTopViewed(safeLimit)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("articleId", a.getArticleId());
            item.put("title", a.getTitle());
            item.put("viewCount", a.getViewCount() == null ? 0 : a.getViewCount());
            item.put("categoryName", a.getCategoryName());
            item.put("authorName", a.getAuthorName());
            result.add(item);
        }
        return result;
    }
    @Override
    public List<Map<String, Object>> publishTrend(int days) {
        int span = Math.min(Math.max(days, 3), 30);

        // 今天往前推 span-1 天的 0 点，作为统计起点
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(span - 1L);

        Map<String, Long> countByDay = new HashMap<>();
        for (Map<String, Object> row : articleMapper.countPublishTrend(from.atStartOfDay())) {
            Object day = row.get("day");
            Object cnt = row.get("cnt");
            if (day != null && cnt instanceof Number) {
                countByDay.put(String.valueOf(day), ((Number) cnt).longValue());
            }
        }

        // 补齐没有数据的日期，前端可以直接按顺序画柱子
        List<Map<String, Object>> result = new ArrayList<>();
        DateTimeFormatter source = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        DateTimeFormatter label = DateTimeFormatter.ofPattern("MM-dd");
        for (int i = 0; i < span; i++) {
            LocalDate date = from.plusDays(i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("day", date.format(label));
            item.put("fullDay", date.format(source));
            item.put("count", countByDay.getOrDefault(date.format(source), 0L));
            result.add(item);
        }
        return result;
    }

    /** 与待办列表保持一致的过滤：ADMIN 不限节点角色 */
    private String roleFilterFor(Long userId) {
        if (userId == null) {
            return null;
        }
        java.util.List<String> roles = userMapper.selectRoleCodesByUserId(userId);
        if (roles != null && roles.contains("ADMIN")) {
            return null;
        }
        return roles == null || roles.isEmpty() ? null : roles.get(0);
    }
}
