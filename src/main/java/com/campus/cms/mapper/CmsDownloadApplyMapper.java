package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsDownloadApply;
import org.apache.ibatis.annotations.Mapper;

/**
 * 下载授权申请 Mapper。
 *
 * <p>继承 {@link BaseMapper} 后通用 CRUD 全部由 MyBatis-Plus 生成，
 * 不需要再手写 XML，也就不会再出现「XML 列名和数据库对不上」的问题。
 */
@Mapper
public interface CmsDownloadApplyMapper extends BaseMapper<CmsDownloadApply> {
}