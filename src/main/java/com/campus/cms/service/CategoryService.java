package com.campus.cms.service;

import com.campus.cms.entity.CmsCategory;

import java.util.List;

/**
 * 栏目服务（乙 · M4）。
 *
 * <p>本接口为编译骨架，树构建、物化路径、删除保护等实现由乙补充；
 * 此处仅声明 PageController 页面渲染所需方法签名。
 */
public interface CategoryService {

    /** 栏目树（含层级父子关系） */
    List<CmsCategory> tree();

    /** 启用栏目平铺列表（下拉用） */
    List<CmsCategory> listEnabled();
}
