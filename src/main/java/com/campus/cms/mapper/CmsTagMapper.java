package com.campus.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.cms.entity.CmsTag;
import org.apache.ibatis.annotations.Mapper;

/**
 * 标签表数据访问。
 *
 * <p>通用 CRUD 由 MyBatis-Plus 的 {@link BaseMapper} 提供；
 * 引用次数刷新写在 resources/mapper/CmsTagMapper.xml 中。
 */
@Mapper
public interface CmsTagMapper extends BaseMapper<CmsTag> {

    /**
     * 刷新全部标签的被引用次数。
     *
     * <p>用一条 UPDATE + 相关子查询一次算完，而不是在 Java 里逐个标签
     * {@code selectCount} 再 {@code updateById}（那是 2N 次数据库往返）。
     */
    int refreshUseCount();
}
