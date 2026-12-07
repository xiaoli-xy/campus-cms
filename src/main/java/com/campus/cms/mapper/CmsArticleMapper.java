package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsArticle;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 文章表数据访问。
 *
 * <p>通用 CRUD 由 MyBatis-Plus 的 {@link BaseMapper} 提供；
 * 多表关联、聚合统计等复杂 SQL 写在 resources/mapper/CmsArticleMapper.xml 中。
 */
@Mapper
public interface CmsArticleMapper extends BaseMapper<CmsArticle> {

    /**
     * 按栏目统计文章数：一次 GROUP BY 拿到全部栏目的计数。
     *
     * <p>这是「解决 N+1」的典型写法：如果按栏目树逐个
     * {@code selectCount(categoryId)}，有 N 个栏目就要查 N 次库；
     * 改成一次聚合查询，再在内存里按 categoryId 取值。
     *
     * @return 每行含 categoryId / cnt 两个键
     */
    List<Map<String, Object>> countGroupByCategory();

    /**
     * 近 N 天的发布量：按 publish_time 的日期分组。
     *
     * <p>只统计已发布（status=3）的文章，用于首页趋势图。
     *
     * @param start 起始时间（含），一般传「今天往前推 N-1 天的 0 点」
     * @return 每行含 day（yyyy-MM-dd）/ cnt 两个键
     */
    List<Map<String, Object>> countPublishTrend(@Param("start") java.time.LocalDateTime start);
    /**
     * 阅读量排行：已发布文章按 view_count 倒序取前 N 条。
     */
    List<CmsArticle> selectTopViewed(@Param("limit") int limit);

    /**
     * 分页查询文章列表（关联栏目名与作者名）。
     *
     * <p>关联信息用 LEFT JOIN 一次取回，避免「先查文章列表、再逐条查栏目名」的 N+1。
     *
     * @param categoryPath 栏目物化路径前缀（如 {@code /1/}），传了就按「整棵子树」过滤，
     *                     这样点父栏目的文章数也能查到子栏目里的文章
     */
    List<CmsArticle> selectArticleList(@Param("keyword") String keyword,
                                       @Param("categoryId") Long categoryId,
                                       @Param("categoryPath") String categoryPath,
                                       @Param("status") Integer status,
                                       @Param("authorId") Long authorId,
                                       @Param("sortField") String sortField,
                                       @Param("asc") boolean asc,
                                       @Param("offset") int offset,
                                       @Param("size") int size);

    /**
     * 统计文章总数，与 {@link #selectArticleList} 使用完全相同 where 条件。
     */
    long countArticleList(@Param("keyword") String keyword,
                          @Param("categoryId") Long categoryId,
                          @Param("categoryPath") String categoryPath,
                          @Param("status") Integer status,
                          @Param("authorId") Long authorId);

    /**
     * 浏览量自增。
     *
     * <p>必须用 {@code view_count = view_count + 1} 由数据库原子完成，
     * 不能先 select 再 set(旧值 + 1)：并发访问时后写会覆盖前写，导致计数丢失。
     */
    int increaseViewCount(@Param("articleId") Long articleId);

    /**
     * 按状态统计文章数：一次 GROUP BY 拿全部状态，供首页看板使用。
     *
     * @return 每行含 status / cnt
     */
    List<Map<String, Object>> countGroupByStatus();

    /**
     * 按标签查已发布文章（标签检索用）。
     *
     * <p>只返回「已发布」的文章：草稿和审批中的内容不应通过检索页暴露。
     */
    List<CmsArticle> selectByTag(@Param("tagId") Long tagId,
                                 @Param("offset") int offset,
                                 @Param("size") int size);

    long countByTag(@Param("tagId") Long tagId);

    /**
     * 全文检索：标题 / 摘要 / 正文三字段模糊匹配（仅已发布）。
     */
    List<CmsArticle> searchKeywords(@Param("keyword") String keyword,
                                    @Param("offset") int offset,
                                    @Param("size") int size);

    long countSearchKeywords(@Param("keyword") String keyword);
}
