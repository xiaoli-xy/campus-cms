package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.cms.entity.CmsCategory;
import com.campus.cms.mapper.CmsCategoryMapper;
import com.campus.cms.service.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 栏目服务实现骨架（乙 · M4）。
 *
 * <p>树构建、物化路径、删除保护等业务由乙在本类内完善；
 * 当前仅提供平铺列表供页面下拉渲染，保证工程可编译可启动。
 */
@Service
public class CategoryServiceImpl implements CategoryService {

    @Autowired
    private CmsCategoryMapper categoryMapper;

    @Override
    public List<CmsCategory> tree() {
        // 骨架阶段返回平铺列表；乙补充父子层级组装
        return listEnabled();
    }

    @Override
    public List<CmsCategory> listEnabled() {
        return categoryMapper.selectList(new LambdaQueryWrapper<CmsCategory>()
                .eq(CmsCategory::getStatus, 1)
                .orderByAsc(CmsCategory::getSortNo));
    }
}
