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
     * 查询完整栏目树。
     *
     * <p>一次查出全部栏目后在内存里按 parentId 分组建树，避免逐层查库。
     * 文章数按“本栏目加所有子孙”累加，否则父栏目会一直显示 0。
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

        // 文章数向上累加：父栏目的数量应包含所有子孙栏目的文章，
        // 否则「校园新闻」这种只用来分类的父栏目会一直显示 0，看上去像数据算错了
        Map<Long, CmsCategory> byId = new HashMap<>();
        for (CmsCategory c : all) {
            byId.put(c.getCategoryId(), c);
        }
        for (CmsCategory c : all) {
            long own = countMap.getOrDefault(c.getCategoryId(), 0L);
            if (own == 0) {
                continue;
            }
            Long pid = c.getParentId();
            int guard = 0;
            while (pid != null && guard++ < 100) {
                CmsCategory parent = byId.get(pid);
                if (parent == null) {
                    break;
                }
                parent.setArticleCount(
                        (parent.getArticleCount() == null ? 0L : parent.getArticleCount()) + own);
                pid = parent.getParentId();
            }
        }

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
        // 先写占位路径：路径里要包含自己的 ID，而 ID 插入后才有
        category.setCatPath("/");
        categoryMapper.insert(category);

        String parentPath = parent == null ? "/" : parent.getCatPath();
        // 拿到自增 ID 后回填真实路径，父路径 + 自己的 ID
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
    /**
     * 修改栏目。
     *
     * <p>改上级时做防环判断：新父栏目的路径不能以自己的路径开头。
     * 父级变化后要重算整棵子树的路径；状态改为停用时级联子孙。
     */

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
            // 防环：新父栏目的路径若以自己为前缀，说明它在本栏目的子树里
            if (newParent.getCatPath() != null
                    && newParent.getCatPath().startsWith(current.getCatPath())) {
                throw new BusinessException("不能把栏目移动到自己的子栏目下，会形成循环引用");
            }
        }

        categoryMapper.updateById(category);

        // 编辑时把状态改成停用，同样要带着子孙一起停用
        if (category.getStatus() != null && category.getStatus() == 0
                && (current.getStatus() == null || current.getStatus() == 1)) {
            disableDescendants(current);
        }

        if (parentChanged) {
            String newParentPath = "/";
            if (newParentId != null) {
                CmsCategory newParent = categoryMapper.selectById(newParentId);
                newParentPath = newParent.getCatPath();
            }
            String newPath = newParentPath + current.getCategoryId() + "/";
            // 换了上级，整棵子树的路径都要跟着重算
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
    /**
     * 删除栏目。先查子栏目，再查文章，两者都为空才允许逻辑删除。
     */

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
        // @TableLogic 会把 delete 改写成 update ... set deleted = 1
        categoryMapper.deleteById(categoryId);
    }
    /**
     * 启用 / 停用切换。停用时级联子孙：否则投稿下拉里还能选到上级已停用的栏目。
     */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleStatus(Long categoryId) {
        CmsCategory current = categoryMapper.selectById(categoryId);
        if (current == null) {
            throw new BusinessException("栏目不存在");
        }
        int next = (current.getStatus() != null && current.getStatus() == 1) ? 0 : 1;

        CmsCategory patch = new CmsCategory();
        patch.setCategoryId(categoryId);
        patch.setStatus(next);
        categoryMapper.updateById(patch);

        // 停用父栏目时，子孙栏目一并停用：否则会出现「父停子启用」的怪状态，
        // 用户还能在投稿下拉里选到一个上级已停用的栏目
        if (next == 0) {
            disableDescendants(current);
        }
    }

    /**
     * 把某个栏目下的所有子孙栏目置为停用。
     *
     * <p>用物化路径前缀一次查出整棵子树，不需要递归查库。
     */
    private void disableDescendants(CmsCategory parent) {
        if (parent.getCatPath() == null || "/".equals(parent.getCatPath())) {
            return;
        }
        List<CmsCategory> descendants = categoryMapper.selectList(
                new LambdaQueryWrapper<CmsCategory>()
                        .likeRight(CmsCategory::getCatPath, parent.getCatPath())
                        .ne(CmsCategory::getCategoryId, parent.getCategoryId())
                        .eq(CmsCategory::getStatus, 1));
        for (CmsCategory c : descendants) {
            CmsCategory patch = new CmsCategory();
            patch.setCategoryId(c.getCategoryId());
            patch.setStatus(0);
            categoryMapper.updateById(patch);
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
