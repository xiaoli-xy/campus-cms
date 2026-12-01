package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsAuditTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 审批任务表数据访问（乙 · M3）。编译骨架，业务方法由乙补充。 */
@Mapper
public interface CmsAuditTaskMapper extends BaseMapper<CmsAuditTask> {

    /** 统计某用户待办任务数（看板用） */
    long countMyTasks(@Param("userId") Long userId);
}
