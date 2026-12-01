package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 标签表数据访问（丙 · M6）。
 */
@Mapper
public interface CmsTagMapper extends BaseMapper<CmsTag> {

    /** 标签云：按引用次数降序取启用标签 */
    List<Map<String, Object>> selectCloud();

    /** 按标签名精确查（建标签前判重） */
    CmsTag selectByName(@Param("tagName") String tagName);

    /** 综合检索：关键词 + 标签 + 栏目，只返回已发布文章（分页数据） */
    List<Map<String, Object>> selectSearch(@Param("keyword") String keyword,
                                           @Param("tagId") Long tagId,
                                           @Param("categoryId") Long categoryId,
                                           @Param("offset") long offset,
                                           @Param("limit") long limit);

    /** 综合检索命中总数 */
    long countSearch(@Param("keyword") String keyword,
                     @Param("tagId") Long tagId,
                     @Param("categoryId") Long categoryId);
}
