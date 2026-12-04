package com.campus.cms.controller;

import com.campus.cms.entity.CmsTag;
import com.campus.cms.service.TagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/tag")
public class TagController {

    @Autowired
    private TagService tagService;

    /**
     * 新增标签
     */
    @PostMapping
    public String add(@RequestBody CmsTag tag){
        tagService.addTag(tag);
        return "ok";
    }

    /**
     * 删除标签
     */
    @DeleteMapping("/{tagId}")
    public String delete(@PathVariable Integer tagId){
        tagService.deleteTag(tagId);
        return "ok";
    }

    /**
     * 获取全部标签
     */
    @GetMapping("/list")
    public List<CmsTag> list(){
        return tagService.listAll();
    }

    /**
     * 给文章绑定标签
     */
    @PostMapping("/bind")
    public String bind(@RequestParam Integer articleId, @RequestParam Integer tagId){
        tagService.bindArticleTag(articleId, tagId);
        return "ok";
    }

    /**
     * 解除文章标签绑定
     */
    @PostMapping("/unbind")
    public String unbind(@RequestParam Integer articleId, @RequestParam Integer tagId){
        tagService.unbindArticleTag(articleId, tagId);
        return "ok";
    }

    /**
     * 根据文章id获取标签列表
     */
    @GetMapping("/article/{articleId}")
    public List<CmsTag> getByArticle(@PathVariable Integer articleId){
        return tagService.getTagsByArticleId(articleId);
    }
}
