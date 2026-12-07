package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsAuditTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 审批任务表（待办驱动）数据访问
 *
 * <p>通用 CRUD 由 MyBatis-Plus 的 {@link BaseMapper} 提供；
 * 待办列表这类多表关联 SQL 写在 resources/mapper/CmsAuditTaskMapper.xml 中。
 */
@Mapper
public interface CmsAuditTaskMapper extends BaseMapper<CmsAuditTask> {

    /**
     * 查「我的待办」：任务所属角色是当前用户拥有的角色之一，且任务未办。
     *
     * <p>用 SQL 的 EXISTS 关联角色表判断，而不是在 Java 里查一次用户角色再过滤，
     * 避免把全部待办捞到内存再筛。
     */
    List<CmsAuditTask> selectMyTasks(@Param("userId") Long userId, @Param("roleFilter") String roleFilter);

    /**
     * 我的待办数量（首页红点用）。
     */
    long countMyTasks(@Param("userId") Long userId, @Param("roleFilter") String roleFilter);
}
