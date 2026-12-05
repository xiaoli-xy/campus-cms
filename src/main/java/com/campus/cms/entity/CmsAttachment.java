package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("cms_attachment")
public class CmsAttachment {

    @TableId(value = "attachment_id", type = IdType.AUTO)
    private Long attachmentId;

    private String originName;
    private String md5;
    private Long uploaderId;
    private String storeName;
    private String ext;
    private String contentType;
    private Long downloadCount;
    private Integer status;
    private Integer deleted;

}
