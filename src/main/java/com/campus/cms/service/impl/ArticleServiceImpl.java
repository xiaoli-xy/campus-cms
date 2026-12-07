package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.cms.common.ArticleStatus;
import com.campus.cms.common.PageResult;
import com.campus.cms.context.UserContext;
import com.campus.cms.entity.CmsArticle;
import com.campus.cms.entity.CmsArticleFlow;
import com.campus.cms.entity.CmsArticleVersion;
import com.campus.cms.entity.CmsCategory;
import com.campus.cms.entity.SysUser;
import com.campus.cms.exception.BusinessException;
import com.campus.cms.mapper.CmsArticleFlowMapper;
import com.campus.cms.mapper.CmsArticleMapper;
import com.campus.cms.mapper.CmsArticleVersionMapper;
import com.campus.cms.mapper.CmsCategoryMapper;
import com.campus.cms.mapper.SysUserMapper;
import com.campus.cms.service.ArticleService;
import com.campus.cms.service.AuditService;
import com.campus.cms.service.TagService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章服务实现（甲·M1 文章内容管理）。
 *
 * <p>三个核心设计：
 * <ol>
 *   <li><b>版本快照</b>：每次保存都往 {@code cms_article_version} 写一份全量副本。
 *       存全量而不是存 diff，是因为回滚时直接覆盖即可，不需要重放补丁链；
 *       文章正文一般几 KB，空间代价可接受。</li>
 *   <li><b>乐观锁</b>：客户端回传 version，MyBatis-Plus 的 {@code @Version}
 *       会在 UPDATE 里自动加 {@code version = version + 1 AND version = 旧值}，
 *       影响行数为 0 就说明有人抢先改了。</li>
 *   <li><b>发布必经审批</b>：状态不会直接跳到已发布，只能通过
 *       {@code AuditService} 的两级审批完成，保证审核链路不可绕过。</li>
 * </ol>
 */
@Service
public class ArticleServiceImpl implements ArticleService {

    private static final Logger log = LoggerFactory.getLogger(ArticleServiceImpl.class);

    /** 排序字段白名单：不在名单里的一律回落到默认排序，杜绝 SQL 注入 */
    private static final List<String> SORTABLE = List.of("viewCount", "publishTime", "title");

    private static final int MAX_TITLE_LENGTH = 200;
    private static final int MAX_SUMMARY_LENGTH = 500;

    @Autowired
    private CmsArticleMapper articleMapper;

    @Autowired
    private CmsArticleVersionMapper versionMapper;

    @Autowired
    private CmsArticleFlowMapper flowMapper;

    @Autowired
    private CmsCategoryMapper categoryMapper;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private AuditService auditService;

    @Autowired
    private TagService tagService;
    /**
     * 多条件分页查询。
     *
     * <p>排序字段先过白名单，非法值直接丢弃，不拼进 SQL。
     * <p>需要“含子栏目”时把栏目条件换成物化路径前缀匹配，一条 SQL 覆盖整棵子树。
     */

    @Override
    public PageResult<CmsArticle> page(int page, int size, String keyword,
                                       Long categoryId, Integer status,
                                       String sortField, boolean asc,
                                       boolean includeChildren) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);

        // 白名单校验，非法值直接丢弃，不拼进 SQL。
        // 注意必须先判 null：List.of(...) 生成的不可变列表在 contains(null) 时会抛 NPE
        // 排序字段先过白名单；必须先判 null，List.of 的集合 contains(null) 会抛 NPE
        String safeSort = (sortField != null && SORTABLE.contains(sortField)) ? sortField : null;
        int offset = (safePage - 1) * safeSize;

        // 需要「含子栏目」时，改成按物化路径前缀过滤，一条 SQL 覆盖整棵子树
        String categoryPath = null;
        Long filterCategoryId = categoryId;
        if (includeChildren && categoryId != null) {
            CmsCategory category = categoryMapper.selectById(categoryId);
            if (category != null && category.getCatPath() != null) {
                categoryPath = category.getCatPath();
                filterCategoryId = null;
            }
        }

        List<CmsArticle> records = articleMapper.selectArticleList(
                keyword, filterCategoryId, categoryPath, status, null, safeSort, asc, offset, safeSize);
        long total = articleMapper.countArticleList(
                keyword, filterCategoryId, categoryPath, status, null);

        long pages = (total + safeSize - 1) / safeSize;
        return new PageResult<>(records, total, safePage, safeSize, pages);
    }
    /**
     * 文章详情。
     *
     * <p>顺带补齐栏目名、作者名、标签 ID。是否累加浏览量由调用方决定：
     * 详情按钮传 true，编辑页与审批页传 false，避免改稿把浏览量刷高。
     */

    @Override
    public CmsArticle detail(Long articleId, boolean countView) {
        if (articleId == null) {
            throw new BusinessException("文章ID不能为空");
        }
        CmsArticle article = articleMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException(404, "文章不存在或已删除");
        }

        CmsCategory category = categoryMapper.selectById(article.getCategoryId());
        if (category != null) {
            article.setCategoryName(category.getCategoryName());
        }
        SysUser author = userMapper.selectById(article.getAuthorId());
        if (author != null) {
            article.setAuthorName(author.getUsername());
        }
        article.setTagIds(tagService.tagsOfArticle(articleId)
                .stream().map(t -> t.getTagId()).collect(java.util.stream.Collectors.toList()));

        // 两个条件都满足才计数：
        //   ① 调用方要求计数（编辑页 / 审核页取数不计数）
        //   ② 文章已发布（草稿、待审核被反复打开不应算作浏览）
        // 两个条件同时满足才计数：调用方要求计数，且文章已发布
        if (countView && ArticleStatus.PUBLISHED == article.getStatus()) {
            articleMapper.increaseViewCount(articleId);
            article.setViewCount((article.getViewCount() == null ? 0 : article.getViewCount()) + 1);
        }
        return article;
    }
    /**
     * 新增文章。
     *
     * <p>强制把状态置为草稿，作者与创建人取当前登录用户，
     * 然后写一条状态轨迹并生成第一份版本快照。
     */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(CmsArticle article) {
        Long authorId = currentUserId();
        validate(article);

        CmsCategory category = categoryMapper.selectById(article.getCategoryId());
        if (category == null) {
            throw new BusinessException("所属栏目不存在");
        }
        if (category.getStatus() != null && category.getStatus() == 0) {
            throw new BusinessException("栏目「" + category.getCategoryName() + "」已停用，不能投稿");
        }

        article.setArticleId(null);
        article.setAuthorId(authorId);
        article.setStatus(ArticleStatus.DRAFT);
        article.setVersion(0);
        if (article.getIsTop() == null) {
            article.setIsTop(0);
        }
        if (article.getViewCount() == null) {
            article.setViewCount(0);
        }
        articleMapper.insert(article);

        saveVersion(article, authorId);
        writeFlow(article.getArticleId(), null, ArticleStatus.DRAFT, authorId, "创建文章");

        if (article.getTagIds() != null) {
            tagService.bindTags(article.getArticleId(), article.getTagIds());
        }
        return article.getArticleId();
    }
    /**
     * 修改文章。
     *
     * <p>三层校验：数据权限（只能改自己的）、审批中禁止修改、乐观锁版本是否过期。
     * 版本过期说明别人已经改过，返回 409 让前端提示刷新。
     */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(CmsArticle article) {
        if (article.getArticleId() == null) {
            throw new BusinessException("文章ID不能为空");
        }
        validate(article);

        CmsArticle current = articleMapper.selectById(article.getArticleId());
        if (current == null) {
            throw new BusinessException("文章不存在");
        }
        checkOwnership(current, currentUserId());
        if (ArticleStatus.isInApproval(current.getStatus())) {
            throw new BusinessException("文章正在审批中，不能编辑。请等待审批完成或联系审核人");
        }
        if (article.getVersion() == null) {
            throw new BusinessException("缺少版本号，请刷新页面后重试");
        }

        // 乐观锁：@Version 会自动拼 WHERE version = #{version}
        int affected = articleMapper.updateById(article);
        if (affected == 0) {
            throw new BusinessException(409, "该文章已被他人修改，请刷新后重新编辑");
        }

        CmsArticle saved = articleMapper.selectById(article.getArticleId());
        saveVersion(saved, currentUserId());

        if (article.getTagIds() != null) {
            tagService.bindTags(article.getArticleId(), article.getTagIds());
        }
    }
    /**
     * 删除文章。审批中的文章不允许删除，其余走逻辑删除。
     */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long articleId) {
        CmsArticle current = articleMapper.selectById(articleId);
        if (current == null) {
            throw new BusinessException("文章不存在");
        }
        checkOwnership(current, currentUserId());
        if (ArticleStatus.isInApproval(current.getStatus())) {
            throw new BusinessException("审批中的文章不能删除，请先撤回审批");
        }
        articleMapper.deleteById(articleId);
    }
    /**
     * 批量提交审核。
     *
     * <p>逐篇校验：数据权限、当前状态是否可提交。通过后改状态、写轨迹、创建初审任务。
     * 任一篇文章不满足条件就整体回滚，避免出现一半提交一半没提交。
     */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchSubmit(List<Long> articleIds) {
        if (articleIds == null || articleIds.isEmpty()) {
            throw new BusinessException("请先选择要提交的文章");
        }
        Long operatorId = currentUserId();
        for (Long id : articleIds) {
            CmsArticle article = articleMapper.selectById(id);
            if (article == null) {
                throw new BusinessException("文章不存在：" + id);
            }
            checkOwnership(article, operatorId);
            if (!ArticleStatus.canSubmit(article.getStatus())) {
                throw new BusinessException("文章《" + article.getTitle() + "》当前状态为「"
                        + ArticleStatus.name(article.getStatus()) + "」，不能提交审核");
            }

            CmsArticle patch = new CmsArticle();
            patch.setArticleId(id);
            patch.setStatus(ArticleStatus.PENDING);
            articleMapper.updateById(patch);

            // 每次状态变化都写一条轨迹，详情页的时间线就是查这张表
            writeFlow(id, article.getStatus(), ArticleStatus.PENDING, operatorId, "提交审核");
            // 文章模块只负责建任务，审批由审核模块处理，两边通过任务表衔接
            auditService.createFirstTask(id, UserContext.getUsername());
        }
    }
    /**
     * 批量下架。只有已发布的文章能下架，其余状态直接拒绝并说明原因。
     */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchOffline(List<Long> articleIds) {
        if (articleIds == null || articleIds.isEmpty()) {
            throw new BusinessException("请先选择要下架的文章");
        }
        Long operatorId = currentUserId();
        for (Long id : articleIds) {
            CmsArticle article = articleMapper.selectById(id);
            if (article == null) {
                continue;
            }
            if (article.getStatus() == null || article.getStatus() != ArticleStatus.PUBLISHED) {
                throw new BusinessException("文章《" + article.getTitle() + "》不是已发布状态，不能下架");
            }
            CmsArticle patch = new CmsArticle();
            patch.setArticleId(id);
            patch.setStatus(ArticleStatus.OFFLINE);
            articleMapper.updateById(patch);

            writeFlow(id, article.getStatus(), ArticleStatus.OFFLINE, operatorId, "批量下架（强制）");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDelete(List<Long> articleIds) {
        if (articleIds == null || articleIds.isEmpty()) {
            throw new BusinessException("请先选择要删除的文章");
        }
        for (Long id : articleIds) {
            CmsArticle article = articleMapper.selectById(id);
            if (article == null) {
                continue;
            }
            if (ArticleStatus.isInApproval(article.getStatus())) {
                throw new BusinessException("文章《" + article.getTitle() + "》审批中，不能删除");
            }
        }
        // 逻辑删除：@TableLogic 自动转成 UPDATE ... SET deleted = 1
        articleMapper.deleteBatchIds(articleIds);
    }

    @Override
    public List<CmsArticleVersion> versions(Long articleId) {
        List<CmsArticleVersion> list = versionMapper.selectList(
                new LambdaQueryWrapper<CmsArticleVersion>()
                        .eq(CmsArticleVersion::getArticleId, articleId)
                        .orderByDesc(CmsArticleVersion::getVersionNo));
        list.forEach(v -> {
            if (v.getEditorId() != null) {
                SysUser editor = userMapper.selectById(v.getEditorId());
                if (editor != null) {
                    v.setEditorName(editor.getUsername());
                }
            }
        });
        return list;
    }

    /**
     * 回滚到指定版本。
     *
     * <p>注意：回滚不是撤销历史，而是"把旧版本内容当成一次新的编辑"，
     * 因此会再产生一个新版本。这样历史始终只增不减，可追溯到"什么时候回滚过"。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rollback(Long articleId, Integer versionNo) {
        CmsArticle article = articleMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException("文章不存在");
        }
        if (ArticleStatus.isInApproval(article.getStatus())) {
            throw new BusinessException("审批中的文章不能回滚版本");
        }

        CmsArticleVersion target = versionMapper.selectOne(
                new LambdaQueryWrapper<CmsArticleVersion>()
                        .eq(CmsArticleVersion::getArticleId, articleId)
                        .eq(CmsArticleVersion::getVersionNo, versionNo));
        if (target == null) {
            throw new BusinessException("指定版本不存在");
        }

        CmsArticle patch = new CmsArticle();
        patch.setArticleId(articleId);
        patch.setTitle(target.getTitle());
        patch.setSummary(target.getSummary());
        patch.setContent(target.getContent());
        patch.setVersion(article.getVersion());
        int affected = articleMapper.updateById(patch);
        if (affected == 0) {
            throw new BusinessException(409, "该文章已被他人修改，请刷新后重试");
        }

        CmsArticle saved = articleMapper.selectById(articleId);
        saveVersion(saved, currentUserId());
        log.info("文章 {} 已回滚到版本 {}", articleId, versionNo);
    }

    // ------------------------------------------------------------------
    // 检索
    // ------------------------------------------------------------------

    @Override
    public PageResult<CmsArticle> byTag(Long tagId, int page, int size) {
        if (tagId == null) {
            throw new BusinessException("标签ID不能为空");
        }
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 50);
        int offset = (safePage - 1) * safeSize;

        List<CmsArticle> records = articleMapper.selectByTag(tagId, offset, safeSize);
        long total = articleMapper.countByTag(tagId);
        long pages = (total + safeSize - 1) / safeSize;
        return new PageResult<>(records, total, safePage, safeSize, pages);
    }

    @Override
    public PageResult<CmsArticle> search(String keyword, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 50);
        int offset = (safePage - 1) * safeSize;

        String kw = StringUtils.hasText(keyword) ? keyword.trim() : null;
        List<CmsArticle> records = articleMapper.searchKeywords(kw, offset, safeSize);
        long total = articleMapper.countSearchKeywords(kw);
        long pages = (total + safeSize - 1) / safeSize;
        return new PageResult<>(records, total, safePage, safeSize, pages);
    }

    // ------------------------------------------------------------------
    // 内部工具
    // ------------------------------------------------------------------

    private Long currentUserId() {
        Long id = UserContext.getUserId();
        if (id == null) {
            throw new BusinessException(401, "登录状态已失效");
        }
        return id;
    }

    /**
     * 数据权限校验（区别于接口层的功能权限）。
     *
     * <p>{@code @RequirePermission("article:edit")} 只回答「这个角色能不能调用编辑接口」，
     * 不回答「能不能编辑这一篇」。如果只做前者，任何普通用户都能改别人的稿子。
     *
     * <p>规则：作者本人可操作；拥有 {@code article:audit} 的编辑 / 总编 / 管理员也可操作。
     */
    private void checkOwnership(CmsArticle article, Long userId) {
        if (userId.equals(article.getAuthorId())) {
            return;
        }
        List<String> perms = userMapper.selectPermCodesByUserId(userId);
        if (perms != null && perms.contains("article:audit")) {
            return;
        }
        throw new BusinessException(403, "只能操作自己提交的文章");
    }
    /**
     * 参数校验：标题、正文必填，标题长度与栏目是否存在都要检查。
     */

    private void validate(CmsArticle article) {
        if (!StringUtils.hasText(article.getTitle())) {
            throw new BusinessException("标题不能为空");
        }
        if (article.getTitle().trim().length() > MAX_TITLE_LENGTH) {
            throw new BusinessException("标题不能超过 " + MAX_TITLE_LENGTH + " 个字");
        }
        article.setTitle(article.getTitle().trim());
        if (article.getSummary() != null && article.getSummary().length() > MAX_SUMMARY_LENGTH) {
            throw new BusinessException("摘要不能超过 " + MAX_SUMMARY_LENGTH + " 个字");
        }
        if (article.getCategoryId() == null) {
            throw new BusinessException("请选择所属栏目");
        }
        if (!StringUtils.hasText(article.getContent())) {
            throw new BusinessException("正文不能为空");
        }
    }

    /**
     * 写一份版本快照，版本号取当前最大值 + 1。
     */
    private void saveVersion(CmsArticle article, Long editorId) {
        Integer max = versionMapper.selectMaxVersionNo(article.getArticleId());
        CmsArticleVersion version = new CmsArticleVersion();
        version.setArticleId(article.getArticleId());
        version.setVersionNo(max == null ? 1 : max + 1);
        version.setTitle(article.getTitle());
        version.setSummary(article.getSummary());
        version.setContent(article.getContent());
        version.setEditorId(editorId);
        versionMapper.insert(version);
    }
    /**
     * 写状态轨迹，记录从哪个状态变到哪个状态、谁操作的、备注是什么。
     */

    private void writeFlow(Long articleId, Integer fromStatus, Integer toStatus,
                           Long operatorId, String remark) {
        CmsArticleFlow flow = new CmsArticleFlow();
        flow.setArticleId(articleId);
        flow.setFromStatus(fromStatus);
        flow.setToStatus(toStatus);
        flow.setOperatorId(operatorId);
        flow.setOperatorName(UserContext.getUsername());
        flow.setRemark(remark);
        flowMapper.insert(flow);
    }
}
