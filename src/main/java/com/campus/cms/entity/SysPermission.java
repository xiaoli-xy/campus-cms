package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 权限点实体，对应表 sys_permission。
 *
 * <p>共 19 个权限点，分菜单级与按钮级：菜单级决定侧边栏是否出现入口，
 * 按钮级决定页面按钮是否渲染、接口是否放行。
 */
@TableName("sys_permission")
public class SysPermission {

    /** 权限主键 */
    @TableId(value = "perm_id", type = IdType.AUTO)
    private Long permId;

    /** 权限名称 */
    private String permName;

    /** 权限码，如 article:edit */
    private String permCode;

    /** 类型：MENU 菜单级／BUTTON 按钮级 */
    private String permType;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    public Long getPermId() {
        return permId;
    }

    public void setPermId(Long permId) {
        this.permId = permId;
    }

    public String getPermName() {
        return permName;
    }

    public void setPermName(String permName) {
        this.permName = permName;
    }

    public String getPermCode() {
        return permCode;
    }

    public void setPermCode(String permCode) {
        this.permCode = permCode;
    }

    public String getPermType() {
        return permType;
    }

    public void setPermType(String permType) {
        this.permType = permType;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

}
