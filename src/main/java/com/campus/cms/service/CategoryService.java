package com.campus.cms.service;

import com.campus.cms.common.PageResult;
import com.campus.cms.entity.CmsCategory;

import java.util.List;

/**
 * 栏目服务（乙·M4 栏目分类管理）。
 */
public interface CategoryService {

    /** 分页查询（平铺列表，管理页用） */
    PageResult<CmsCategory> page(int page, int size, String categoryName, Integer status);

    /** 全量树形结构（下拉、导航用），无限层级 */
    List<CmsCategory> tree();

    /** 启用状态的栏目平铺列表（下拉框用） */
    List<CmsCategory> listEnabled();

    /** 新增，返回新栏目ID */
    Long create(CmsCategory category);

    /** 修改（含变更父级后的子树路径重算） */
    void update(CmsCategory category);

    /** 删除（有子栏目或有关联文章时拒绝） */
    void delete(Long categoryId);

    /** 启用 / 停用切换 */
    void toggleStatus(Long categoryId);
}
