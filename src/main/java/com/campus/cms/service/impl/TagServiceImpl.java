package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 标签服务实现（丙·M6）。
 */
@Service
public class TagServiceImpl implements TagService {

    @Autowired
    private CmsTagMapper tagMapper;

    @Autowired
    private CmsArticleTagMapper articleTagMapper;

    @Override
    public List<CmsTag> listAll() {
        return tagMapper.selectList(new LambdaQueryWrapper<CmsTag>()
                .eq(CmsTag::getStatus, 1)
                .orderByDesc(CmsTag::getUseCount)
                .orderByAsc(CmsTag::getTagId));
    }

    @Override
    public List<CmsTag> cloud() {
        return tagMapper.selectList(new LambdaQueryWrapper<CmsTag>()
                .eq(CmsTag::getStatus, 1)
                .gt(CmsTag::getUseCount, 0)
                .orderByDesc(CmsTag::getUseCount)
                .orderByAsc(CmsTag::getTagId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CmsTag tag) {
        validate(tag);
        Long exists = tagMapper.selectCount(new LambdaQueryWrapper<CmsTag>()
                .eq(CmsTag::getTagName, tag.getTagName().trim()));
        if (exists != null && exists > 0) {
            throw new BusinessException("标签「" + tag.getTagName().trim() + "」已存在");
        }
        tag.setTagId(null);
        tag.setTagName(tag.getTagName().trim());
        if (!StringUtils.hasText(tag.getTagColor())) {
            tag.setTagColor("#0d6efd");
        }
        if (tag.getUseCount() == null) {
            tag.setUseCount(0);
        }
        if (tag.getStatus() == null) {
            tag.setStatus(1);
        }
        tagMapper.insert(tag);
        return tag.getTagId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(CmsTag tag) {
        if (tag.getTagId() == null) {
            throw new BusinessException("标签ID不能为空");
        }
        validate(tag);
        Long dup = tagMapper.selectCount(new LambdaQueryWrapper<CmsTag>()
                .eq(CmsTag::getTagName, tag.getTagName().trim())
                .ne(CmsTag::getTagId, tag.getTagId()));
        if (dup != null && dup > 0) {
            throw new BusinessException("已存在同名标签");
        }
        tag.setTagName(tag.getTagName().trim());
        tagMapper.updateById(tag);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long tagId) {
        CmsTag tag = tagMapper.selectById(tagId);
        if (tag == null) {
            throw new BusinessException("标签不存在");
        }
        // 先解绑文章，再删标签，保证关联表不留孤儿行
        articleTagMapper.delete(new LambdaQueryWrapper<CmsArticleTag>()
                .eq(CmsArticleTag::getTagId, tagId));
        tagMapper.deleteById(tagId);
    }

    /**
     * 重新绑定标签：先删旧关联，再插新关联，最后刷新引用计数。
     *
     * <p>整个过程在一个事务里，避免「旧关联已删、新关联没插上」的中间态。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindTags(Long articleId, List<Long> tagIds) {
        if (articleId == null) {
            throw new BusinessException("文章ID不能为空");
        }
        articleTagMapper.delete(new LambdaQueryWrapper<CmsArticleTag>()
                .eq(CmsArticleTag::getArticleId, articleId));

        if (tagIds != null && !tagIds.isEmpty()) {
            // 去重并保持顺序，防止前端传来重复ID触发唯一索引冲突
            Set<Long> distinct = new LinkedHashSet<>(tagIds);
            for (Long tagId : distinct) {
                if (tagId == null) {
                    continue;
                }
                if (tagMapper.selectById(tagId) == null) {
                    throw new BusinessException("标签不存在：" + tagId);
                }
                CmsArticleTag link = new CmsArticleTag();
                link.setArticleId(articleId);
                link.setTagId(tagId);
                articleTagMapper.insert(link);
            }
        }
        tagMapper.refreshUseCount();
    }

    @Override
    public List<CmsTag> tagsOfArticle(Long articleId) {
        List<CmsArticleTag> links = articleTagMapper.selectList(
                new LambdaQueryWrapper<CmsArticleTag>().eq(CmsArticleTag::getArticleId, articleId));
        if (links.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> ids = links.stream().map(CmsArticleTag::getTagId).collect(Collectors.toList());
        return tagMapper.selectBatchIds(ids);
    }

    private void validate(CmsTag tag) {
        if (!StringUtils.hasText(tag.getTagName())) {
            throw new BusinessException("标签名不能为空");
        }
        if (tag.getTagName().trim().length() > 30) {
            throw new BusinessException("标签名不能超过 30 个字");
        }
    }
}
