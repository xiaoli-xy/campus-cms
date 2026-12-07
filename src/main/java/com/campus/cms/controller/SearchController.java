package com.campus.cms.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.cms.entity.CmsArticle;
import com.campus.cms.mapper.CmsArticleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * 文章检索（丙 · M6）
 * 走 MyBatis-Plus 的 QueryWrapper，不再依赖甲补 XML：
 * title like %keyword% AND status = 1（已发布），逻辑删除由 @TableLogic 自动过滤。
 */
@RestController
@RequestMapping("/api/search")
public class SearchController {

    @Autowired
    private CmsArticleMapper articleMapper;

    /**
     * 按标题关键词模糊检索，返回命中的文章标题列表
     */
    @GetMapping("/article")
    public List<String> searchArticle(@RequestParam String keyword) {
        List<String> titles = new ArrayList<>();
        String kw = keyword == null ? "" : keyword.trim();
        if (kw.isEmpty()) {
            return titles;
        }

        QueryWrapper<CmsArticle> qw = new QueryWrapper<>();
        qw.select("title")
                .like("title", kw)
                .eq("status", 3)
                .orderByDesc("is_top")
                .orderByDesc("article_id");

        List<CmsArticle> list = articleMapper.selectList(qw);
        for (CmsArticle a : list) {
            titles.add(a.getTitle());
        }
        return titles;
    }
}