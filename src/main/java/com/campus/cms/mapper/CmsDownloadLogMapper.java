package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsDownloadLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 附件下载日志表数据访问。
 *
 * <p>通用 CRUD 由 MyBatis-Plus 的 {@link BaseMapper} 提供；
 * 多表关联、聚合统计等复杂 SQL 写在 resources/mapper/CmsDownloadLogMapper.xml 中。
 */
@Mapper
public interface CmsDownloadLogMapper extends BaseMapper<CmsDownloadLog> {
}
