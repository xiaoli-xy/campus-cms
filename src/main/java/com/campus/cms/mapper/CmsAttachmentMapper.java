package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsAttachment;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CmsAttachmentMapper extends BaseMapper<CmsAttachment> {

    // 根据md5查询附件，用来判断文件是否已经上传过
    CmsAttachment selectByMd5(String md5);

}
