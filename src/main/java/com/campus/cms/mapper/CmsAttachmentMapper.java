package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsAttachment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 附件 Mapper
 * 必须继承 BaseMapper<CmsAttachment>，
 * 因为 StatServiceImpl 第 99 行用了:
 *   attachmentMapper.selectCount(new LambdaQueryWrapper<CmsAttachment>())
 */
@Mapper
public interface CmsAttachmentMapper extends BaseMapper<CmsAttachment> {

    // 秒传查询已改到 Service 里用 LambdaQueryWrapper（md5 + uploader_id），
    // 不再需要自定义 selectByMd5，保持接口干净、只依赖 MP 通用方法
}
