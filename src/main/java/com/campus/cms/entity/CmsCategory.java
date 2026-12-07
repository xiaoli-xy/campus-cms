package com.campus.cms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 栏目实体，对应表 cms_category。
 *
 * <p>栏目是不限层级的树。parentId 负责维护父子关系与建树，
 * catPath 冗余存从根到自己的完整路径，用来一条 SQL 查整棵子树，
 * 也用来判断“是否把栏目挪到了自己的子孙下面”。
 */
@TableName("cms_category")
public class CmsCategory {

    /** 栏目主键，自增；回填路径时要用到它 */
    @TableId(value = "category_id", type = IdType.AUTO)
    private Long categoryId;

    /** 栏目名称，最长 50 字，允许同级重名 */
    private String categoryName;

    /** 父栏目 ID，NULL 表示顶级 */
    private Long parentId;

    /** 物化路径，如 /1/7/19/ */
    private String catPath;

    /** 同级排序号，升序，新增时取同级最大值加 10 */
    private Integer sortNo;

    /** 状态：1 启用 0 停用，停用父栏目会级联子孙 */
    private Integer status;

    /** 栏目简介，最长 200 字 */
    private String description;

    /** 创建时间 */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 更新时间 */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除标记 */
    @TableLogic
    private Integer deleted;

    /** 非表字段：子栏目列表，建树时填充 */
    @TableField(exist = false)
    private List<CmsCategory> children;

    /** 非表字段：本栏目及所有子孙的文章数合计 */
    @TableField(exist = false)
    private Long articleCount;

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getCatPath() {
        return catPath;
    }

    public void setCatPath(String catPath) {
        this.catPath = catPath;
    }

    public Integer getSortNo() {
        return sortNo;
    }

    public void setSortNo(Integer sortNo) {
        this.sortNo = sortNo;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }

    public List<CmsCategory> getChildren() {
        return children;
    }

    public void setChildren(List<CmsCategory> children) {
        this.children = children;
    }

    public Long getArticleCount() {
        return articleCount;
    }

    public void setArticleCount(Long articleCount) {
        this.articleCount = articleCount;
    }

}
