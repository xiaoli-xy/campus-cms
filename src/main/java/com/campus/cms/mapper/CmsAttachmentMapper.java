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

    /**
     * 按 MD5 查未删除的同内容附件（MD5 秒传去重用）
     */
    CmsAttachment selectByMd5(String md5);
}
