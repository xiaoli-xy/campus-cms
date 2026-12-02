package com.campus.cms.mapper;

import com.campus.cms.entity.CmsDownloadApply;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface CmsDownloadApplyMapper {
    int insert(CmsDownloadApply record);
    List<CmsDownloadApply> selectAll();
    CmsDownloadApply selectById(@Param("applyId") Long applyId);
    int update(CmsDownloadApply record);
}
