package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsComment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 评论表数据访问。
 *
 * <p>通用 CRUD 由 MyBatis-Plus 的 {@link BaseMapper} 提供；
 * 带作者名称的列表 SQL 写在 resources/mapper/CmsCommentMapper.xml 中。
 */
@Mapper
public interface CmsCommentMapper extends BaseMapper<CmsComment> {

    /** 某篇文章的评论（含评论人账号、文章标题） */
    List<CmsComment> selectByArticle(@Param("articleId") Long articleId,
                                     @Param("offset") int offset,
                                     @Param("size") int size);

    long countByArticle(@Param("articleId") Long articleId);

    /** 管理端评论列表：按状态、关键词（内容或文章标题）过滤 */
    List<CmsComment> selectAdminList(@Param("status") Integer status,
                                     @Param("keyword") String keyword,
                                     @Param("offset") int offset,
                                     @Param("size") int size);

    long countAdminList(@Param("status") Integer status,
                        @Param("keyword") String keyword);
}
