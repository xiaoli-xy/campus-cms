package com.campus.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.cms.common.ArticleStatus;
import com.campus.cms.context.UserContext;
import com.campus.cms.entity.CmsArticle;
import com.campus.cms.entity.CmsAttachment;
import com.campus.cms.entity.CmsCategory;
import com.campus.cms.entity.CmsComment;
import com.campus.cms.entity.CmsCommentReport;
import com.campus.cms.entity.SysUser;
import com.campus.cms.mapper.CmsArticleMapper;
import com.campus.cms.mapper.CmsAttachmentMapper;
import com.campus.cms.mapper.CmsAuditTaskMapper;
import com.campus.cms.mapper.CmsCategoryMapper;
import com.campus.cms.mapper.CmsCommentMapper;
import com.campus.cms.mapper.CmsCommentReportMapper;
import com.campus.cms.mapper.SysUserMapper;
import com.campus.cms.service.StatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计看板实现（公共模块）。
 *
 * <p>所有计数都用「一次聚合查询」而不是「循环里逐个 count」，
 * 否则看板打开一次就要发几十条 SQL。
 */
@Service
public class StatServiceImpl implements StatService {

    @Autowired
    private CmsArticleMapper articleMapper;

    @Autowired
    private CmsCommentMapper commentMapper;

    @Autowired
    private CmsCommentReportMapper reportMapper;

    @Autowired
    private CmsAttachmentMapper attachmentMapper;

    @Autowired
    private CmsCategoryMapper categoryMapper;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private CmsAuditTaskMapper taskMapper;

    @Override
    public Map<String, Object> overview() {
        Map<String, Object> data = new HashMap<>();

        // 文章各状态：一次 GROUP BY
        long total = 0;
        long pending = 0;
        long reviewing = 0;
        long published = 0;
        Map<Integer, Long> statusCount = new HashMap<>();
        for (Map<String, Object> row : articleMapper.countGroupByStatus()) {
            Object s = row.get("status");
            Object c = row.get("cnt");
            if (s instanceof Number && c instanceof Number) {
                int code = ((Number) s).intValue();
                long count = ((Number) c).longValue();
                statusCount.put(code, count);
                total += count;
                if (code == ArticleStatus.PENDING) {
                    pending = count;
                } else if (code == ArticleStatus.REVIEWING) {
                    reviewing = count;
                } else if (code == ArticleStatus.PUBLISHED) {
                    published = count;
                }
            }
        }

        data.put("articleTotal", total);
        data.put("articlePending", pending);
        data.put("articleReviewing", reviewing);
        data.put("articlePublished", published);
        data.put("articleRejected", statusCount.getOrDefault(ArticleStatus.REJECTED, 0L));
        data.put("articleDraft", statusCount.getOrDefault(ArticleStatus.DRAFT, 0L));
        data.put("articleOffline", statusCount.getOrDefault(ArticleStatus.OFFLINE, 0L));

        data.put("commentTotal", commentMapper.selectCount(
                new LambdaQueryWrapper<CmsComment>().eq(CmsComment::getStatus, 1)));
        data.put("reportPending", reportMapper.selectCount(
                new LambdaQueryWrapper<CmsCommentReport>().eq(CmsCommentReport::getStatus, 0)));
        data.put("attachmentTotal", attachmentMapper.selectCount(
                new LambdaQueryWrapper<CmsAttachment>()));
        data.put("categoryTotal", categoryMapper.selectCount(
                new LambdaQueryWrapper<CmsCategory>()));
        data.put("userTotal", userMapper.selectCount(new LambdaQueryWrapper<SysUser>()));

        Long userId = UserContext.getUserId();
        data.put("myPendingTasks", userId == null ? 0L : taskMapper.countMyTasks(userId));

        return data;
    }

    @Override
    public List<Map<String, Object>> categoryDistribution() {
        // 一次查出 栏目ID → 文章数，再补上栏目名；没有文章的栏目补 0
        Map<Long, Long> countMap = new HashMap<>();
        for (Map<String, Object> row : articleMapper.countGroupByCategory()) {
            Object id = row.get("categoryId");
            Object cnt = row.get("cnt");
            if (id instanceof Number && cnt instanceof Number) {
                countMap.put(((Number) id).longValue(), ((Number) cnt).longValue());
            }
        }

        List<CmsCategory> categories = categoryMapper.selectList(
                new LambdaQueryWrapper<CmsCategory>().orderByAsc(CmsCategory::getSortNo));
        List<Map<String, Object>> result = new ArrayList<>();
        for (CmsCategory category : categories) {
            Map<String, Object> item = new HashMap<>();
            item.put("categoryId", category.getCategoryId());
            item.put("categoryName", category.getCategoryName());
            item.put("count", countMap.getOrDefault(category.getCategoryId(), 0L));
            result.add(item);
        }
        return result;
    }
}
