package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.cms.entity.CmsArticleTag;
import com.campus.cms.entity.CmsTag;
import com.campus.cms.mapper.CmsArticleTagMapper;
import com.campus.cms.mapper.CmsTagMapper;
import com.campus.cms.service.TagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class TagServiceImpl implements TagService {

    @Autowired
    private CmsTagMapper cmsTagMapper;

    @Autowired
    private CmsArticleTagMapper articleTagMapper;

    @Override
    public void addTag(CmsTag tag) {
        if (tag.getStatus() == null) {
            tag.setStatus(1);
        }
        if (tag.getUseCount() == null) {
            tag.setUseCount(0);
        }
        cmsTagMapper.insert(tag);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTag(Long tagId) {
        // 先删除关联（同时让被解绑的标签引用数回退）
        List<CmsArticleTag> relations = articleTagMapper.selectList(
                new LambdaQueryWrapper<CmsArticleTag>().eq(CmsArticleTag::getTagId, tagId));
        if (relations != null) {
            for (CmsArticleTag relation : relations) {
                unbindArticleTag(relation.getArticleId(), tagId);
            }
        }

        // 删除标签
        cmsTagMapper.deleteById(tagId);
    }

    @Override
    public List<CmsTag> listAll() {
        return cmsTagMapper.selectList(null);
    }

    @Override
    public List<CmsTag> cloud() {
        LambdaQueryWrapper<CmsTag> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CmsTag::getStatus, 1)
                .orderByDesc(CmsTag::getUseCount)
                .orderByAsc(CmsTag::getTagId);
        return cmsTagMapper.selectList(wrapper);
    }

    @Override
    public void bindArticleTag(Long articleId, Long tagId) {
        if (articleId == null || tagId == null) {
            return;
        }
        // 幂等：已绑定就直接返回，避免重复插入撞唯一键 uk_article_tag
        Long exists = articleTagMapper.selectCount(new LambdaQueryWrapper<CmsArticleTag>()
                .eq(CmsArticleTag::getArticleId, articleId)
                .eq(CmsArticleTag::getTagId, tagId));
        if (exists != null && exists > 0) {
            return;
        }

        CmsArticleTag articleTag = new CmsArticleTag();
        articleTag.setArticleId(articleId);
        articleTag.setTagId(tagId);
        articleTagMapper.insert(articleTag);

        // 引用数 +1：直接让数据库自增，避免并发下「先查后改」丢更新
        cmsTagMapper.update(null, new LambdaUpdateWrapper<CmsTag>()
                .setSql("use_count = use_count + 1")
                .eq(CmsTag::getTagId, tagId));
    }

    @Override
    public void unbindArticleTag(Long articleId, Long tagId) {
        if (articleId == null || tagId == null) {
            return;
        }
        int deleted = articleTagMapper.delete(new LambdaQueryWrapper<CmsArticleTag>()
                .eq(CmsArticleTag::getArticleId, articleId)
                .eq(CmsArticleTag::getTagId, tagId));

        // 只有真的删掉了关联记录，引用数才 -1，且不会减成负数
        if (deleted > 0) {
            cmsTagMapper.update(null, new LambdaUpdateWrapper<CmsTag>()
                    .setSql("use_count = use_count - 1")
                    .eq(CmsTag::getTagId, tagId)
                    .apply("use_count > 0"));
        }
    }

    @Override
    public List<CmsTag> getTagsByArticleId(Long articleId) {
        if (articleId == null) {
            return new ArrayList<>();
        }
        return articleTagMapper.selectTagsByArticleId(articleId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindTags(Long articleId, List<Long> tagIds) {
        if (articleId == null) {
            return;
        }
        // 1. 先清空原有的（走 unbind，顺便把 use_count 回退）
        List<CmsTag> old = getTagsByArticleId(articleId);
        if (old != null) {
            for (CmsTag t : old) {
                unbindArticleTag(articleId, t.getTagId());
            }
        }
        // 2. 再写入新的；tagIds 为空表示解绑全部
        if (tagIds != null && !tagIds.isEmpty()) {
            for (Long tagId : tagIds) {
                bindArticleTag(articleId, tagId);
            }
        }
    }

    @Override
    public List<CmsTag> tagsOfArticle(Long articleId) {
        return getTagsByArticleId(articleId);
    }
}