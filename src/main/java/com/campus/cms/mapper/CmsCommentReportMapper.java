package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsCommentReport;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 评论举报单数据访问。
 *
 * <p>通用 CRUD 由 MyBatis-Plus 的 {@link BaseMapper} 提供；
 * 带关联名称的列表 SQL 写在 resources/mapper/CmsCommentReportMapper.xml 中。
 */
@Mapper
public interface CmsCommentReportMapper extends BaseMapper<CmsCommentReport> {

    /** 举报单列表（含被举报评论内容、举报人、处理人） */
    List<CmsCommentReport> selectReportList(@Param("status") Integer status,
                                            @Param("offset") int offset,
                                            @Param("size") int size);

    long countReportList(@Param("status") Integer status);
}
