package com.campus.cms.service.impl;

import com.campus.cms.entity.CmsArticleTag;
import com.campus.cms.entity.CmsTag;
import com.campus.cms.mapper.CmsArticleTagMapper;
import com.campus.cms.mapper.CmsTagMapper;
import com.campus.cms.service.TagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TagServiceImpl implements TagService {

    @Autowired
    private CmsTagMapper tagMapper;

    @Autowired
    private CmsArticleTagMapper articleTagMapper;

    @Override
    public int addTag(CmsTag tag) {
        if (tag.getCreateTime() == null) {
            tag.setCreateTime(new Date());
        }
        if (tag.getRefCount() == null) {
            tag.setRefCount(0);
        }
        return tagMapper.insert(tag);
    }

    @Override
    public int deleteTag(Integer tagId) {
        return tagMapper.deleteById(tagId);
    }

    @Override
    public CmsTag getById(Integer tagId) {
        return tagMapper.selectById(tagId);
    }

    @Override
    public List<CmsTag> listAll() {
        return tagMapper.selectAll();
    }

    @Transactional
    @Override
    public void bindArticleTag(Integer articleId, Integer tagId) {
        CmsArticleTag record = new CmsArticleTag();
        record.setArticleId(articleId);
        record.setTagId(tagId);
        record.setCreateTime(new Date());
        articleTagMapper.insert(record);
        // 引用计数 +1
        tagMapper.updateRefCount(tagId, 1);
    }

    @Transactional
    @Override
    public void unbindArticleTag(Integer articleId, Integer tagId) {
        articleTagMapper.deleteByArticleAndTag(articleId, tagId);
        // 引用计数 -1
        tagMapper.updateRefCount(tagId, -1);
    }

    @Override
    public List<CmsTag> getTagsByArticleId(Integer articleId) {
        List<CmsArticleTag> list = articleTagMapper.selectByArticleId(articleId);
        return list.stream()
                .map(item -> tagMapper.selectById(item.getTagId()))
                .collect(Collectors.toList());
    }
}
