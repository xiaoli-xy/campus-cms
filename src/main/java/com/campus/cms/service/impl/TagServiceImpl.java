package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.cms.common.ArticleStatus;
import com.campus.cms.common.PageResult;
import com.campus.cms.entity.CmsArticleTag;
import com.campus.cms.entity.CmsTag;
import com.campus.cms.exception.BusinessException;
import com.campus.cms.mapper.CmsArticleTagMapper;
import com.campus.cms.mapper.CmsTagMapper;
import com.campus.cms.service.TagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 标签与内容检索服务实现（丙 · M6）。
 */
@Service
public class TagServiceImpl implements TagService {

    @Autowired
    private CmsTagMapper tagMapper;

    @Autowired
    private CmsArticleTagMapper articleTagMapper;

    @Override
    public PageResult<CmsTag> page(int page, int size, String keyword) {
        Page<CmsTag> p = new Page<>(Math.max(page, 1), Math.max(size, 1));
        LambdaQueryWrapper<CmsTag> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(CmsTag::getTagName, keyword.trim());
        }
        wrapper.orderByDesc(CmsTag::getUseCount).orderByAsc(CmsTag::getTagId);
        Page<CmsTag> result = tagMapper.selectPage(p, wrapper);
        return new PageResult<>(result.getRecords(), result.getTotal(),
                result.getCurrent(), result.getSize(), result.getPages());
    }

    @Override
    public List<CmsTag> listAll() {
        return tagMapper.selectList(new LambdaQueryWrapper<CmsTag>()
                .eq(CmsTag::getStatus, 1)
                .orderByDesc(CmsTag::getUseCount)
                .orderByAsc(CmsTag::getTagId));
    }

    @Override
    public List<Map<String, Object>> cloud() {
        return tagMapper.selectCloud();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void create(String tagName, String tagColor) {
        String name = requireTagName(tagName);
        if (tagMapper.selectByName(name) != null) {
            throw new BusinessException("标签名已存在");
        }
        CmsTag tag = new CmsTag();
        tag.setTagName(name);
        tag.setTagColor(StringUtils.hasText(tagColor) ? tagColor.trim() : "#0d6efd");
        tag.setUseCount(0);
        tag.setStatus(1);
        tagMapper.insert(tag);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long tagId, String tagName, String tagColor) {
        CmsTag tag = requireTag(tagId);
        String name = requireTagName(tagName);
        CmsTag same = tagMapper.selectByName(name);
        if (same != null && !same.getTagId().equals(tagId)) {
            throw new BusinessException("标签名已存在");
        }
        tag.setTagName(name);
        if (StringUtils.hasText(tagColor)) {
            tag.setTagColor(tagColor.trim());
        }
        tagMapper.updateById(tag);
    }

    @Override
    public void toggleStatus(Long tagId) {
        CmsTag tag = requireTag(tagId);
        tag.setStatus(tag.getStatus() == 1 ? 0 : 1);
        tagMapper.updateById(tag);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long tagId) {
        requireTag(tagId);
        // 先解绑所有文章关联，再删标签
        articleTagMapper.delete(new LambdaQueryWrapper<CmsArticleTag>()
                .eq(CmsArticleTag::getTagId, tagId));
        tagMapper.deleteById(tagId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindArticleTags(Long articleId, List<Long> tagIds) {
        if (articleId == null) {
            throw new BusinessException("文章ID不能为空");
        }
        List<Long> current = articleTagMapper.selectTagIdsByArticle(articleId);

        // 去掉本次未选择的旧标签
        if (tagIds != null) {
            for (Long oldId : current) {
                if (!tagIds.contains(oldId)) {
                    articleTagMapper.deleteByArticleAndTag(articleId, oldId);
                    decrementUseCount(oldId);
                }
            }
            // 新增本次勾选、尚未绑定的标签
            for (Long tagId : tagIds) {
                if (tagId == null) {
                    continue;
                }
                CmsTag tag = tagMapper.selectById(tagId);
                if (tag == null || tag.getStatus() == 0) {
                    continue;
                }
                if (!current.contains(tagId)) {
                    CmsArticleTag link = new CmsArticleTag();
                    link.setArticleId(articleId);
                    link.setTagId(tagId);
                    articleTagMapper.insert(link);
                    incrementUseCount(tagId);
                }
            }
        } else {
            for (Long oldId : current) {
                articleTagMapper.deleteByArticleAndTag(articleId, oldId);
                decrementUseCount(oldId);
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unbind(Long articleId, Long tagId) {
        if (articleId == null || tagId == null) {
            throw new BusinessException("文章与标签不能为空");
        }
        articleTagMapper.deleteByArticleAndTag(articleId, tagId);
        decrementUseCount(tagId);
    }

    @Override
    public PageResult<Map<String, Object>> search(int page, int size, String keyword,
                                                  Long tagId, Long categoryId) {
        int current = Math.max(page, 1);
        int pageSize = Math.max(size, 1);
        long total = tagMapper.countSearch(keyword, tagId, categoryId);
        List<Map<String, Object>> records = tagMapper.selectSearch(
                keyword, tagId, categoryId, (current - 1) * pageSize, pageSize);
        long pages = total == 0 ? 0 : (long) Math.ceil(total * 1.0 / pageSize);
        return new PageResult<>(records, total, current, pageSize, pages);
    }

    @Override
    public List<Long> tagIdsOfArticle(Long articleId) {
        return articleTagMapper.selectTagIdsByArticle(articleId);
    }

    private CmsTag requireTag(Long tagId) {
        if (tagId == null) {
            throw new BusinessException("标签ID不能为空");
        }
        CmsTag tag = tagMapper.selectById(tagId);
        if (tag == null) {
            throw new BusinessException(404, "标签不存在");
        }
        return tag;
    }

    private String requireTagName(String tagName) {
        if (!StringUtils.hasText(tagName) || tagName.trim().length() < 1 || tagName.trim().length() > 30) {
            throw new BusinessException("标签名长度需在 1~30 个字符");
        }
        return tagName.trim();
    }

    private void incrementUseCount(Long tagId) {
        CmsTag tag = tagMapper.selectById(tagId);
        if (tag != null) {
            tag.setUseCount((tag.getUseCount() == null ? 0 : tag.getUseCount()) + 1);
            tagMapper.updateById(tag);
        }
    }

    private void decrementUseCount(Long tagId) {
        CmsTag tag = tagMapper.selectById(tagId);
        if (tag != null) {
            int count = tag.getUseCount() == null ? 0 : tag.getUseCount();
            tag.setUseCount(Math.max(0, count - 1));
            tagMapper.updateById(tag);
        }
    }
}
