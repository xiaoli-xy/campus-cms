package com.campus.cms.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 页面跳转（公共模块）。
 *
 * <p>只做入口重定向：根路径与 {@code /index} 都跳到登录页，
 * 避免用户直接访问域名时看到 Tomcat 的 404 页。
 */
@Controller
public class PageController {

    @GetMapping("/")
    public String root() {
        return "redirect:/static/login.html";
    }

    @GetMapping("/index")
    public String index() {
        return "redirect:/static/index.html";
    }
}
