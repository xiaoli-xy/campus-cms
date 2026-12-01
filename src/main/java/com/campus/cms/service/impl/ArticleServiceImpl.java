package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.cms.common.ArticleStatus;
import com.campus.cms.common.PageResult;
import com.campus.cms.entity.CmsArticle;
import com.campus.cms.mapper.CmsArticleMapper;
import com.campus.cms.service.ArticleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 文章服务实现骨架（甲 · M1）。
 *
 * <p>版本快照、乐观锁并发编辑、批量上下架等业务由甲在本类内完善；
 * 当前仅提供基础分页查询供首页最新文章渲染。
 */
@Service
public class ArticleServiceImpl implements ArticleService {

    @Autowired
    private CmsArticleMapper articleMapper;

    @Override
    public PageResult<CmsArticle> page(int page, int size, String keyword, Long categoryId,
                                      Integer status, Long authorId, boolean onlyPublished) {
        Page<CmsArticle> p = new Page<>(Math.max(page, 1), Math.max(size, 1));
        LambdaQueryWrapper<CmsArticle> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(CmsArticle::getTitle, keyword.trim());
        }
        if (categoryId != null) {
            wrapper.eq(CmsArticle::getCategoryId, categoryId);
        }
        if (status != null) {
            wrapper.eq(CmsArticle::getStatus, status);
        }
        if (authorId != null) {
            wrapper.eq(CmsArticle::getAuthorId, authorId);
        }
        if (onlyPublished) {
            wrapper.eq(CmsArticle::getStatus, ArticleStatus.PUBLISHED);
        }
        wrapper.orderByDesc(CmsArticle::getArticleId);
        Page<CmsArticle> result = articleMapper.selectPage(p, wrapper);
        List<CmsArticle> records = result.getRecords();
        return new PageResult<>(records, result.getTotal(),
                result.getCurrent(), result.getSize(), result.getPages());
    }
}
