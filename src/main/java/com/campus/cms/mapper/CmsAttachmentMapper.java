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

    /* 你自己的自定义方法保留，例如：
    CmsAttachment selectByMd5(String md5);
    */
}
