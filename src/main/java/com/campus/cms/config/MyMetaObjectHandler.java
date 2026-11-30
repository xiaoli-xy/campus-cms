package com.campus.cms.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 公共字段自动填充（公共模块）。
 *
 * <p>实体上用 {@code @TableField(fill = ...)} 标注的字段，在 insert / update 时
 * 由 MyBatis-Plus 回调本类自动写入，业务代码不需要手动 set 时间。
 *
 * <p>为什么用自动填充而不是数据库默认值：
 * <ul>
 *   <li>{@code ON UPDATE CURRENT_TIMESTAMP} 只在记录真的被改时生效，
 *       而 MyBatis-Plus 的动态 SQL 可能只更新部分字段，行为与预期不一致</li>
 *   <li>时间由应用统一生成，多台机器部署时不会因数据库时钟不同而错乱</li>
 * </ul>
 */
@Component
public class MyMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        LocalDateTime now = LocalDateTime.now();
        // strictInsertFill 只在字段为 null 时填充，不会覆盖调用方显式设置的值
        this.strictInsertFill(metaObject, "createTime", LocalDateTime.class, now);
        this.strictInsertFill(metaObject, "updateTime", LocalDateTime.class, now);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());
    }
}
