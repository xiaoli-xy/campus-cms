package com.campus.cms.controller;

import com.campus.cms.annotation.OperationLog;
import com.campus.cms.annotation.RequirePermission;
import com.campus.cms.common.Result;
import com.campus.cms.entity.CmsSensitiveWord;
import com.campus.cms.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 敏感词库管理（甲·M2）
 *
 * <p>增删后会立即触发 Trie 树重建，无需重启应用。
 */
@RestController
@RequestMapping("/api/sensitive-words")
public class SensitiveWordController {

    @Autowired
    private CommentService commentService;

    @GetMapping
    @RequirePermission("comment:manage")
    public Result<List<CmsSensitiveWord>> list() {
        return Result.ok(commentService.listWords());
    }

    /**
     * 新增敏感词。
     *
     * <p>请求体：{@code {"word":"代考","level":2}}；level 1 替换、2 拦截。
     */
    @PostMapping
    @RequirePermission("comment:manage")
    @OperationLog("新增敏感词")
    public Result<Long> add(@RequestBody Map<String, Object> body) {
        String word = body.get("word") == null ? null : body.get("word").toString();
        Integer level = body.get("level") == null ? null : ((Number) body.get("level")).intValue();
        return Result.ok("已添加", commentService.addWord(word, level));
    }

    @DeleteMapping("/{wordId}")
    @RequirePermission("comment:manage")
    @OperationLog("删除敏感词")
    public Result<Void> delete(@PathVariable Long wordId) {
        commentService.deleteWord(wordId);
        return Result.ok("已删除", null);
    }
}
