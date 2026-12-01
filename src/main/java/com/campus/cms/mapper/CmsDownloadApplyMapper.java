package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsDownloadApply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 机密附件下载授权申请单数据访问（丙 · M5）。
 */
@Mapper
public interface CmsDownloadApplyMapper extends BaseMapper<CmsDownloadApply> {

    /** 分页查询授权申请单（关联附件名、申请人、审批人） */
    List<Map<String, Object>> selectApplyPage(@Param("status") Integer status,
                                              @Param("applicantId") Long applicantId);

    /** 统计申请单总数 */
    long countApplyPage(@Param("status") Integer status,
                        @Param("applicantId") Long applicantId);

    /**
     * 校验当前用户对某附件是否存在「已通过且未过期」的授权。
     *
     * @return 命中的申请单（含 expire_time），无授权返回 null
     */
    CmsDownloadApply selectValidApply(@Param("attachmentId") Long attachmentId,
                                      @Param("userId") Long userId);
}
