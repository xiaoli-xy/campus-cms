package com.campus.cms.service;

import com.campus.cms.common.PageResult;
import com.campus.cms.entity.CmsArticle;

/**
 * 文章服务（甲 · M1）。
 *
 * <p>本接口为编译骨架，增删改、版本快照、乐观锁并发编辑等实现由甲补充；
 * 此处仅声明 PageController 页面渲染所需方法签名。
 */
public interface ArticleService {

    /**
     * 文章分页查询（骨架签名，参数对齐甲的多条件检索）。
     *
     * @param keyword    标题关键词
     * @param categoryId 栏目ID
     * @param status     状态
     * @param authorId   作者ID
     * @param sort       排序字段
     * @param onlyPublished 是否只取已发布
     */
    PageResult<CmsArticle> page(int page, int size, String keyword, Long categoryId,
                                Integer status, Long authorId, boolean onlyPublished);
}
