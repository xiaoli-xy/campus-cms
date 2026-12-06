package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsAttachment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 附件元信息表数据访问（丙·M5 附件管理）。
 */
@Mapper
public interface CmsAttachmentMapper extends BaseMapper<CmsAttachment> {

    /** 附件的相对路径（下载时按 ID 取，绝不拼接用户输入） */
    String selectFilePathById(@Param("attachmentId") Long attachmentId);

    /** 分页列表（关联上传人、文章标题、密级名称） */
    List<CmsAttachment> selectPageList(@Param("keyword") String keyword,
                                       @Param("secretLevel") Integer secretLevel,
                                       @Param("offset") int offset,
                                       @Param("size") int size);

    long countPageList(@Param("keyword") String keyword,
                       @Param("secretLevel") Integer secretLevel);

    /**
     * 下载次数原子自增。
     *
     * <p>必须交给数据库做 {@code download_count = download_count + 1}，
     * 先查再写会在并发下载时互相覆盖。
     */
    int increaseDownloadCount(@Param("attachmentId") Long attachmentId);

    /** 下载量排行（统计看板用） */
    List<CmsAttachment> selectTopDownloaded(@Param("limit") int limit);
}
