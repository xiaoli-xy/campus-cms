package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.cms.entity.CmsArticleTag;
import com.campus.cms.entity.CmsTag;
import com.campus.cms.mapper.CmsArticleTagMapper;
import com.campus.cms.mapper.CmsTagMapper;
import com.campus.cms.service.TagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class TagServiceImpl implements TagService {

    @Autowired
    private CmsTagMapper cmsTagMapper;

    @Autowired
    private CmsArticleTagMapper articleTagMapper;

    @Override
    public void addTag(CmsTag tag) {
        cmsTagMapper.insert(tag);
    }

    @Override
    public void deleteTag(Long tagId) {
        // 先删除关联
        LambdaQueryWrapper<CmsArticleTag> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CmsArticleTag::getTagId, tagId);
        articleTagMapper.delete(wrapper);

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
        CmsArticleTag articleTag = new CmsArticleTag();
        articleTag.setArticleId(articleId);
        articleTag.setTagId(tagId);
        articleTagMapper.insert(articleTag);
    }

    @Override
    public void unbindArticleTag(Long articleId, Long tagId) {
        LambdaQueryWrapper<CmsArticleTag> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CmsArticleTag::getArticleId, articleId)
                .eq(CmsArticleTag::getTagId, tagId);
        articleTagMapper.delete(wrapper);
    }

    @Override
    public List<CmsTag> getTagsByArticleId(Long articleId) {
        return articleTagMapper.selectTagsByArticleId(articleId);
    }
}
