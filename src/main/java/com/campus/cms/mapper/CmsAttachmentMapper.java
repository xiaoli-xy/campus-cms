package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsAttachment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 附件表数据访问（丙 · M5）。
 *
 * <p>通用 CRUD 由 MyBatis-Plus 的 {@link BaseMapper} 提供；
 * 分页多条件检索、关联上传人 / 文章名等复杂 SQL 写在
 * {@code resources/mapper/CmsAttachmentMapper.xml} 中。
 */
@Mapper
public interface CmsAttachmentMapper extends BaseMapper<CmsAttachment> {

    /**
     * 分页 + 多条件模糊检索附件（含上传人账号、关联文章标题）。
     *
     * @param keyword    文件名 / 原始名模糊
     * @param secretLevel 密级，可空
     * @param status     状态，可空
     * @param uploaderId 上传人，可空
     */
    List<Map<String, Object>> selectAttachmentPage(@Param("keyword") String keyword,
                                                    @Param("secretLevel") Integer secretLevel,
                                                    @Param("status") Integer status,
                                                    @Param("uploaderId") Long uploaderId);

    /** 统计符合条件的附件总数（与上面的检索条件一致） */
    long countAttachmentPage(@Param("keyword") String keyword,
                             @Param("secretLevel") Integer secretLevel,
                             @Param("status") Integer status,
                             @Param("uploaderId") Long uploaderId);

    /** 按 MD5 找已存在且未删除的同内容附件（秒传复用存储路径） */
    CmsAttachment selectByMd5(@Param("md5") String md5);
}
