package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsOfflineApply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 文章下线申请数据访问
 *
 * <p>通用 CRUD 由 MyBatis-Plus 的 {@link BaseMapper} 提供；
 * 带关联名称的列表 SQL 写在 resources/mapper/CmsOfflineApplyMapper.xml 中。
 */
@Mapper
public interface CmsOfflineApplyMapper extends BaseMapper<CmsOfflineApply> {

    /**
     * 下线申请分页列表（关联文章标题、申请人、审批人）。
     *
     * @param status 审批状态，null 表示全部
     */
    List<CmsOfflineApply> selectApplyList(@Param("status") Integer status,
                                          @Param("offset") int offset,
                                          @Param("size") int size);

    long countApplyList(@Param("status") Integer status);
}
