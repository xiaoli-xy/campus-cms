package com.campus.cms.mapper;

import com.campus.cms.entity.CmsDownloadLog;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

public interface CmsDownloadLogMapper {
    int insert(@Param("record") CmsDownloadLog record);
}
