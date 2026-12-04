package com.campus.cms.mapper;

import com.campus.cms.entity.CmsTag;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface CmsTagMapper {

    int insert(CmsTag tag);

    int deleteById(Integer tagId);

    CmsTag selectById(Integer tagId);

    List<CmsTag> selectAll();

    /**
     * 更新标签引用计数
     */
    int updateRefCount(@Param("tagId") Integer tagId, @Param("delta") int delta);
}
