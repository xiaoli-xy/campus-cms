package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsDownloadLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 附件下载日志表数据访问（丙 · M5）。
 */
@Mapper
public interface CmsDownloadLogMapper extends BaseMapper<CmsDownloadLog> {
}
