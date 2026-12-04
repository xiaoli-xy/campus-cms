package com.campus.cms.controller;

//import com.campus.cms.entity.CmsArticle;
//import com.campus.cms.mapper.CmsArticleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    //@Autowired(required = false)
    //private CmsArticleMapper articleMapper;

    /**
     * 根据文章标题模糊检索（待补充mapper方法）
     */
    @GetMapping("/article")
    public List<String> searchArticle(@RequestParam String keyword){
        // TODO: 后续在CmsArticleMapper补充 selectByTitleLike
        return new ArrayList<>();
    }
}
