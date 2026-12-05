package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsDownloadLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 附件下载日志 Mapper。
 *
 * <p>继承 {@link BaseMapper}，insert / selectCount 等通用方法由 MyBatis-Plus 生成，
 * 列名按实体字段自动映射，避免手写 XML 写错列。
 */
@Mapper
public interface CmsDownloadLogMapper extends BaseMapper<CmsDownloadLog> {
}