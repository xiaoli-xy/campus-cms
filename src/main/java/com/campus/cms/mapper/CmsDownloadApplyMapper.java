package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsDownloadApply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 机密附件下载授权申请单数据访问（丙·M5）。
 */
@Mapper
public interface CmsDownloadApplyMapper extends BaseMapper<CmsDownloadApply> {

    List<CmsDownloadApply> selectApplyList(@Param("status") Integer status,
                                           @Param("offset") int offset,
                                           @Param("size") int size);

    long countApplyList(@Param("status") Integer status);
}
