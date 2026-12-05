package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsArticleVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 文章版本快照表数据访问。
 */
@Mapper
public interface CmsArticleVersionMapper extends BaseMapper<CmsArticleVersion> {

    /**
     * 取当前最大版本号。
     *
     * <p>用 {@code MAX()} 而不是 {@code count()}：即使历史版本被清理，
     * 版本号也不会重复，避免唯一索引 {@code uk_ver_article_no} 冲突。
     *
     * @return 没有任何版本时返回 null
     */
    Integer selectMaxVersionNo(@Param("articleId") Long articleId);
}
