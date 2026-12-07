package com.campus.cms.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.cms.entity.CmsArticle;
import com.campus.cms.entity.CmsArticleTag;
import com.campus.cms.entity.CmsTag;
import com.campus.cms.mapper.CmsArticleMapper;
import com.campus.cms.mapper.CmsArticleTagMapper;
import com.campus.cms.mapper.CmsTagMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 文章检索 + 标签聚合检索（丙 · M6）
 *
 * <p>两个入口：</p>
 * <ul>
 *   <li>{@code GET /api/search/article?keyword=} —— 标题模糊匹配，同时兼容“关键词正好是标签名”的情况
 *       （标签名命中时把该标签下的文章一并带出来），避免在搜索框里输入「校园生活」搜不到东西。</li>
 *   <li>{@code GET /api/search/byTag?tagId=} —— 按标签聚合检索，点标签云走这里。</li>
 * </ul>
 * 结果统一只返回已发布（status = 3）的文章，逻辑删除由 @TableLogic 自动过滤。
 */
@RestController
@RequestMapping("/api/search")
public class SearchController {

    /** 文章状态：3 = 已发布 */
    private static final int STATUS_PUBLISHED = 3;

    /** 结果里摘要最多展示的字数 */
    private static final int SUMMARY_MAX = 60;

    @Autowired
    private CmsArticleMapper articleMapper;

    @Autowired
    private CmsTagMapper tagMapper;

    @Autowired
    private CmsArticleTagMapper articleTagMapper;

    /**
     * 按标题关键词检索；关键词命中标签名时，同时返回该标签下的文章。
     */
    @GetMapping("/article")
    public List<Map<String, Object>> searchArticle(@RequestParam String keyword) {
        String kw = keyword == null ? "" : keyword.trim();
        if (kw.isEmpty()) {
            return new ArrayList<>();
        }

        List<Long> articleIds = new ArrayList<>();
        List<CmsTag> hitTags = tagMapper.selectList(
                new QueryWrapper<CmsTag>().like("tag_name", kw));
        for (CmsTag t : hitTags) {
            articleIds.addAll(articleIdsOfTag(t.getTagId()));
        }

        QueryWrapper<CmsArticle> qw = new QueryWrapper<>();
        qw.eq("status", STATUS_PUBLISHED);
        if (articleIds.isEmpty()) {
            qw.like("title", kw);
        } else {
            qw.and(w -> w.like("title", kw)
                    .or()
                    .in("article_id", articleIds));
        }
        qw.orderByDesc("is_top").orderByDesc("article_id");

        return toItems(articleMapper.selectList(qw));
    }

    /**
     * 按标签聚合检索：返回该标签下所有文章，已发布的正常列出，未发布的只计数不展示。
     *
     * @param tagId   标签主键
     * @param keyword 可选，在标签结果里再按标题过滤
     */
    @GetMapping("/byTag")
    public Map<String, Object> searchByTag(@RequestParam Long tagId,
                                           @RequestParam(required = false) String keyword) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tagId", tagId);

        CmsTag tag = tagMapper.selectById(tagId);
        result.put("tagName", tag == null ? "" : tag.getTagName());

        List<Long> ids = articleIdsOfTag(tagId);
        if (ids.isEmpty()) {
            result.put("total", 0);
            result.put("published", 0);
            result.put("items", new ArrayList<>());
            return result;
        }

        // 关联文章总数（含草稿/待审核等未发布状态）
        Long total = articleMapper.selectCount(
                new QueryWrapper<CmsArticle>().in("article_id", ids));

        QueryWrapper<CmsArticle> qw = new QueryWrapper<>();
        qw.in("article_id", ids).eq("status", STATUS_PUBLISHED);
        String kw = keyword == null ? "" : keyword.trim();
        if (!kw.isEmpty()) {
            qw.like("title", kw);
        }
        qw.orderByDesc("is_top").orderByDesc("article_id");
        List<CmsArticle> published = articleMapper.selectList(qw);

        result.put("total", total == null ? 0 : total.intValue());
        result.put("published", published.size());
        result.put("items", toItems(published));
        return result;
    }

    /**
     * 标签云：返回启用中的标签，附上「关联文章总数」与「已发布篇数」，
     * 这样标签上标的数字和点进去看到的条数对得上。
     */
    @GetMapping("/tagCloud")
    public List<Map<String, Object>> tagCloud() {
        List<CmsTag> tags = tagMapper.selectList(
                new QueryWrapper<CmsTag>().ne("status", 0).orderByDesc("use_count").orderByAsc("tag_id"));

        List<Map<String, Object>> cloud = new ArrayList<>();
        for (CmsTag t : tags) {
            List<Long> ids = articleIdsOfTag(t.getTagId());
            int published = 0;
            if (!ids.isEmpty()) {
                Long c = articleMapper.selectCount(new QueryWrapper<CmsArticle>()
                        .in("article_id", ids)
                        .eq("status", STATUS_PUBLISHED));
                published = c == null ? 0 : c.intValue();
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("tagId", t.getTagId());
            m.put("tagName", t.getTagName());
            m.put("total", ids.size());
            m.put("published", published);
            cloud.add(m);
        }
        return cloud;
    }

    // ------------------------------------------------------------------ 内部方法

    /** 取某个标签下关联的全部文章 id（不限状态） */
    private List<Long> articleIdsOfTag(Long tagId) {
        List<Long> ids = new ArrayList<>();
        if (tagId == null) {
            return ids;
        }
        List<CmsArticleTag> links = articleTagMapper.selectList(
                new QueryWrapper<CmsArticleTag>().eq("tag_id", tagId));
        for (CmsArticleTag link : links) {
            ids.add(link.getArticleId());
        }
        return ids;
    }

    /** 实体 -> 前端展示结构（不返回正文） */
    private List<Map<String, Object>> toItems(List<CmsArticle> list) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (CmsArticle a : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("articleId", a.getArticleId());
            m.put("title", a.getTitle());
            m.put("summary", brief(a.getSummary()));
            m.put("viewCount", a.getViewCount());
            items.add(m);
        }
        return items;
    }

    private String brief(String s) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        return t.length() <= SUMMARY_MAX ? t : t.substring(0, SUMMARY_MAX) + "…";
    }
}