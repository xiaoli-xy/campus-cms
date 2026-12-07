package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.campus.cms.common.PageResult;
import com.campus.cms.entity.CmsArticle;
import com.campus.cms.entity.CmsCategory;
import com.campus.cms.exception.BusinessException;
import com.campus.cms.mapper.CmsArticleMapper;
import com.campus.cms.mapper.CmsCategoryMapper;
import com.campus.cms.service.CategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 栏目服务实现（乙·M4 栏目分类管理）。
 *
 * <p>三个关键设计：
 * <ol>
 *   <li><b>物化路径 cat_path</b>：每个栏目存 {@code /1/7/} 这样的路径，
 *       查整棵子树只需 {@code WHERE cat_path LIKE '/1/7/%'} 一条 SQL，
 *       不需要递归查库。移动栏目时批量重算子树路径。</li>
 *   <li><b>建树在内存完成</b>：一次查出全部栏目，用 Map 分组后在内存组装父子关系。
 *       N 个栏目只查 1 次库，而不是每个节点递归查一次。</li>
 *   <li><b>文章数用一次 GROUP BY</b>：不是每个栏目 count 一次。</li>
 * </ol>
 */
@Service
public class CategoryServiceImpl implements CategoryService {

    private static final int MAX_PATH_LENGTH = 255;

    @Autowired
    private CmsCategoryMapper categoryMapper;

    @Autowired
    private CmsArticleMapper articleMapper;

    @Override
    public PageResult<CmsCategory> page(int page, int size, String categoryName, Integer status) {
        Page<CmsCategory> p = new Page<>(Math.max(page, 1), Math.max(size, 1));
        LambdaQueryWrapper<CmsCategory> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(categoryName)) {
            wrapper.like(CmsCategory::getCategoryName, categoryName.trim());
        }
        if (status != null) {
            wrapper.eq(CmsCategory::getStatus, status);
        }
        wrapper.orderByAsc(CmsCategory::getSortNo).orderByAsc(CmsCategory::getCategoryId);

        Page<CmsCategory> result = categoryMapper.selectPage(p, wrapper);
        return new PageResult<>(result.getRecords(), result.getTotal(),
                result.getCurrent(), result.getSize(), result.getPages());
    }

    /**
     * 全量树。一次查库 + 内存递归组装，层级不限。
     */
    @Override
    public List<CmsCategory> tree() {
        List<CmsCategory> all = categoryMapper.selectList(new LambdaQueryWrapper<CmsCategory>()
                .orderByAsc(CmsCategory::getSortNo)
                .orderByAsc(CmsCategory::getCategoryId));
        if (all.isEmpty()) {
            return new ArrayList<>();
        }

        // 每个栏目的文章数：一次 GROUP BY 拿全表，再按 categoryId 取
        Map<Long, Long> countMap = new HashMap<>();
        for (Map<String, Object> row : articleMapper.countGroupByCategory()) {
            Object id = row.get("categoryId");
            Object cnt = row.get("cnt");
            if (id instanceof Number && cnt instanceof Number) {
                countMap.put(((Number) id).longValue(), ((Number) cnt).longValue());
            }
        }
        all.forEach(c -> c.setArticleCount(countMap.getOrDefault(c.getCategoryId(), 0L)));

        // 按父ID分组；parentId 为 null 的是顶级
        Map<Long, List<CmsCategory>> byParent = all.stream()
                .filter(c -> c.getParentId() != null)
                .collect(Collectors.groupingBy(CmsCategory::getParentId));

        List<CmsCategory> roots = all.stream()
                .filter(c -> c.getParentId() == null)
                .sorted(Comparator.comparing(CmsCategory::getSortNo,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList());

        for (CmsCategory root : roots) {
            attachChildren(root, byParent);
        }
        return roots;
    }

    /**
     * 递归挂子节点。用递归而不是两层循环，才能支持不限层级（三级、四级栏目）。
     */
    private void attachChildren(CmsCategory parent, Map<Long, List<CmsCategory>> byParent) {
        List<CmsCategory> children = byParent.get(parent.getCategoryId());
        if (children == null || children.isEmpty()) {
            parent.setChildren(new ArrayList<>());
            return;
        }
        children.sort(Comparator.comparing(CmsCategory::getSortNo,
                Comparator.nullsLast(Comparator.naturalOrder())));
        parent.setChildren(children);
        for (CmsCategory child : children) {
            attachChildren(child, byParent);
        }
    }

    @Override
    public List<CmsCategory> listEnabled() {
        return categoryMapper.selectList(new LambdaQueryWrapper<CmsCategory>()
                .eq(CmsCategory::getStatus, 1)
                .orderByAsc(CmsCategory::getSortNo)
                .orderByAsc(CmsCategory::getCategoryId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CmsCategory category) {
        validate(category);

        CmsCategory parent = null;
        if (category.getParentId() != null) {
            parent = categoryMapper.selectById(category.getParentId());
            if (parent == null) {
                throw new BusinessException("上级栏目不存在");
            }
            if (parent.getStatus() != null && parent.getStatus() == 0) {
                throw new BusinessException("上级栏目已停用，不能在其下新建子栏目");
            }
        }

        category.setCategoryId(null);
        if (category.getSortNo() == null) {
            // 不传排序号时排到同级最后：取同级最大排序号 + 10。
            // 早期版本默认给 0，新栏目会莫名跑到最前面，用户视角很反直觉。
            category.setSortNo(nextSortNo(category.getParentId()));
        }
        if (category.getStatus() == null) {
            category.setStatus(1);
        }
        // 先给一个占位路径，拿到自增ID后再回填真实路径
        category.setCatPath("/");
        categoryMapper.insert(category);

        String parentPath = parent == null ? "/" : parent.getCatPath();
        String path = parentPath + category.getCategoryId() + "/";
        if (path.length() > MAX_PATH_LENGTH) {
            throw new BusinessException("栏目层级过深");
        }
        CmsCategory patch = new CmsCategory();
        patch.setCategoryId(category.getCategoryId());
        patch.setCatPath(path);
        categoryMapper.updateById(patch);

        return category.getCategoryId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(CmsCategory category) {
        if (category.getCategoryId() == null) {
            throw new BusinessException("栏目ID不能为空");
        }
        validate(category);

        CmsCategory current = categoryMapper.selectById(category.getCategoryId());
        if (current == null) {
            throw new BusinessException("栏目不存在");
        }

        Long newParentId = category.getParentId();
        boolean parentChanged = !sameParent(current.getParentId(), newParentId);

        if (parentChanged && newParentId != null) {
            if (newParentId.equals(category.getCategoryId())) {
                throw new BusinessException("不能把自己设为上级栏目");
            }
            CmsCategory newParent = categoryMapper.selectById(newParentId);
            if (newParent == null) {
                throw new BusinessException("上级栏目不存在");
            }
            // 防环：新父级的路径不能以自己为前缀，否则会形成循环引用
            if (newParent.getCatPath() != null
                    && newParent.getCatPath().startsWith(current.getCatPath())) {
                throw new BusinessException("不能把栏目移动到自己的子栏目下，会形成循环引用");
            }
        }

        categoryMapper.updateById(category);

        if (parentChanged) {
            String newParentPath = "/";
            if (newParentId != null) {
                CmsCategory newParent = categoryMapper.selectById(newParentId);
                newParentPath = newParent.getCatPath();
            }
            String newPath = newParentPath + current.getCategoryId() + "/";
            refreshSubtreePath(current.getCatPath(), newPath);
        }
    }

    /**
     * 重算子树路径：把以 oldPath 开头的所有栏目路径前缀替换成 newPath。
     *
     * <p>先查出受影响的栏目再逐条更新，而不是用 SQL 的 REPLACE()：
     * 后者在路径中恰好出现相同数字时可能误替换。
     */
    private void refreshSubtreePath(String oldPath, String newPath) {
        if (oldPath == null || oldPath.equals(newPath)) {
            return;
        }
        List<CmsCategory> affected = categoryMapper.selectList(new LambdaQueryWrapper<CmsCategory>()
                .likeRight(CmsCategory::getCatPath, oldPath));
        for (CmsCategory c : affected) {
            String path = newPath + c.getCatPath().substring(oldPath.length());
            if (path.length() > MAX_PATH_LENGTH) {
                throw new BusinessException("栏目层级过深，无法移动");
            }
            CmsCategory patch = new CmsCategory();
            patch.setCategoryId(c.getCategoryId());
            patch.setCatPath(path);
            categoryMapper.updateById(patch);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long categoryId) {
        CmsCategory category = categoryMapper.selectById(categoryId);
        if (category == null) {
            throw new BusinessException("栏目不存在");
        }

        // 删除保护一：还有子栏目
        Long childCount = categoryMapper.selectCount(new LambdaQueryWrapper<CmsCategory>()
                .eq(CmsCategory::getParentId, categoryId));
        if (childCount != null && childCount > 0) {
            throw new BusinessException("该栏目下还有 " + childCount + " 个子栏目，请先删除子栏目");
        }

        // 删除保护二：还有关联文章
        Long articleCount = articleMapper.selectCount(new LambdaQueryWrapper<CmsArticle>()
                .eq(CmsArticle::getCategoryId, categoryId));
        if (articleCount != null && articleCount > 0) {
            throw new BusinessException("该栏目下还有 " + articleCount + " 篇文章，无法删除");
        }

        // @TableLogic 自动转成 UPDATE ... SET deleted = 1
        categoryMapper.deleteById(categoryId);
    }

    @Override
    public void toggleStatus(Long categoryId) {
        CmsCategory current = categoryMapper.selectById(categoryId);
        if (current == null) {
            throw new BusinessException("栏目不存在");
        }
        CmsCategory patch = new CmsCategory();
        patch.setCategoryId(categoryId);
        patch.setStatus(current.getStatus() != null && current.getStatus() == 1 ? 0 : 1);
        categoryMapper.updateById(patch);
    }

    /**
     * 同级上移 / 下移。
     *
     * <p>实现要点：
     * <ol>
     *   <li>只取同父级（parent_id 相同，顶级则都为 NULL）的兄弟，
     *       按 sort_no、category_id 排好序，找到自己的位置</li>
     *   <li>与相邻的那一条交换位置；越界说明已经在头 / 尾，直接提示</li>
     *   <li>交换后按 10 的间隔整体重排，
     *       这样即使原来存在 sort_no 相同的记录，顺序也能稳定下来</li>
     * </ol>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void move(Long categoryId, String direction) {
        if (categoryId == null) {
            throw new BusinessException("栏目ID不能为空");
        }
        CmsCategory current = categoryMapper.selectById(categoryId);
        if (current == null) {
            throw new BusinessException("栏目不存在");
        }

        boolean up = !"down".equalsIgnoreCase(direction);

        LambdaQueryWrapper<CmsCategory> wrapper = new LambdaQueryWrapper<>();
        if (current.getParentId() == null) {
            wrapper.isNull(CmsCategory::getParentId);
        } else {
            wrapper.eq(CmsCategory::getParentId, current.getParentId());
        }
        wrapper.orderByAsc(CmsCategory::getSortNo).orderByAsc(CmsCategory::getCategoryId);
        List<CmsCategory> siblings = categoryMapper.selectList(wrapper);

        int index = -1;
        for (int i = 0; i < siblings.size(); i++) {
            if (categoryId.equals(siblings.get(i).getCategoryId())) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            throw new BusinessException("栏目不存在");
        }

        int target = up ? index - 1 : index + 1;
        if (target < 0) {
            throw new BusinessException("已经在最前面了");
        }
        if (target >= siblings.size()) {
            throw new BusinessException("已经在最后面了");
        }

        Collections.swap(siblings, index, target);
        for (int i = 0; i < siblings.size(); i++) {
            int newSort = (i + 1) * 10;
            CmsCategory item = siblings.get(i);
            if (item.getSortNo() == null || item.getSortNo() != newSort) {
                CmsCategory patch = new CmsCategory();
                patch.setCategoryId(item.getCategoryId());
                patch.setSortNo(newSort);
                categoryMapper.updateById(patch);
            }
        }
    }

    /**
     * 同级的下一个排序号：最大 sort_no + 10，没有兄弟则给 10。
     */
    private int nextSortNo(Long parentId) {
        LambdaQueryWrapper<CmsCategory> wrapper = new LambdaQueryWrapper<>();
        if (parentId == null) {
            wrapper.isNull(CmsCategory::getParentId);
        } else {
            wrapper.eq(CmsCategory::getParentId, parentId);
        }
        wrapper.orderByDesc(CmsCategory::getSortNo).last("LIMIT 1");
        CmsCategory last = categoryMapper.selectOne(wrapper);
        if (last == null || last.getSortNo() == null) {
            return 10;
        }
        return last.getSortNo() + 10;
    }

    private void validate(CmsCategory category) {
        if (!StringUtils.hasText(category.getCategoryName())) {
            throw new BusinessException("栏目名称不能为空");
        }
        if (category.getCategoryName().trim().length() > 50) {
            throw new BusinessException("栏目名称不能超过 50 个字");
        }
        category.setCategoryName(category.getCategoryName().trim());
        if (category.getStatus() != null && category.getStatus() != 0 && category.getStatus() != 1) {
            throw new BusinessException("状态值只能是 0 或 1");
        }
    }

    private boolean sameParent(Long a, Long b) {
        if (a == null && b == null) {
            return true;
        }
        return a != null && a.equals(b);
    }
}
