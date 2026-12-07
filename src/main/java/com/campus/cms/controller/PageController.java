package com.campus.cms.controller;

import com.campus.cms.common.ArticleStatus;
import com.campus.cms.entity.CmsCategory;
import com.campus.cms.interceptor.LoginInterceptor;
import com.campus.cms.service.ArticleService;
import com.campus.cms.service.AuditService;
import com.campus.cms.service.CategoryService;
import com.campus.cms.service.StatService;
import com.campus.cms.service.TagService;
import com.campus.cms.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 页面控制器（公共模块）。
 *
 * <p>视图层改为 JSP：每个页面方法返回视图名，由
 * {@code /WEB-INF/views/xxx.jsp} 渲染，视图解析器在 {@code SpringMvcConfig} 里配置。
 *
 * <p>服务端负责三件事，其余交互仍由页面里的 jQuery 调 RESTful 接口完成：
 * <ol>
 *   <li><b>菜单按权限渲染</b>：查当前用户的权限码，只把有权限的菜单项放进 Model，
 *       JSP 用 {@code <c:forEach>} 输出——未授权菜单根本不会出现在 HTML 里，
 *       比前端 JS 隐藏更彻底</li>
 *   <li><b>首屏统计数据</b>：首页的数字由服务端算好直接渲染，不闪烁</li>
 *   <li><b>下拉字典</b>：栏目、标签、状态字典等在服务端查好，JSP 直接生成 option</li>
 * </ol>
 */
@Controller
public class PageController {

    /** 页面菜单定义：key / 文本 / 路径 / 需要的权限（null 表示登录即可） */
    private static final String[][] MENUS = {
            {"index",      "后台首页",   "/index",      null},
            {"category",   "栏目管理",   "/category",   null},
            {"article",    "文章管理",   "/article",    null},
            {"audit",      "待办审批",   "/audit",      "article:audit"},
            {"comment",    "评论与举报", "/comment",    "comment:manage"},
            {"attachment", "附件管理",   "/attachment", null},
            {"search",     "标签检索",   "/search",     null},
            {"log",        "操作日志",   "/log",        "log:view"},
            {"user",       "用户管理",   "/users",      "user:manage"}
    };

    @Autowired
    private UserService userService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private ArticleService articleService;

    @Autowired
    private AuditService auditService;

    @Autowired
    private StatService statService;

    @Autowired
    private TagService tagService;

    // ------------------------------------------------------------------
    // 登录页
    // ------------------------------------------------------------------

    /** 根路径进入首页（未登录会被拦截器转到登录页） */
    @GetMapping("/")
    public String root() {
        return "redirect:/index";
    }

    /** 登录页 */
    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("buildVersion", com.campus.cms.common.BuildInfo.VERSION);
        return "login";
    }

    // ------------------------------------------------------------------
    // 业务页面
    // ------------------------------------------------------------------

    @GetMapping("/index")
    public String index(Model model, HttpSession session) {
        shell(model, session, "index", "数据总览", "内容、审核、评论、附件的整体运行情况");
        model.addAttribute("overview", statService.overview());
        model.addAttribute("latest", articleService
                .page(1, 5, null, null, null, null, false, false).getRecords());
        if (hasPerm(session, "article:audit")) {
            model.addAttribute("myTasks", auditService.myTasks(currentUserId(session)));
        }
        return "index";
    }

    @GetMapping("/category")
    public String category(Model model, HttpSession session) {
        shell(model, session, "category", "栏目管理", "多级栏目树，支持无限层级、排序、启停与删除保护");
        model.addAttribute("categoryTree", categoryService.tree());
        return "category";
    }

    @GetMapping("/article")
    public String article(Model model, HttpSession session) {
        shell(model, session, "article", "文章管理", "发布必须经两级审批；批量操作为提交审核 / 紧急下架 / 删除");
        model.addAttribute("categories", categoryService.tree());
        model.addAttribute("statusDict", statusDict());
        return "article";
    }

    @GetMapping("/article/edit")
    public String articleEdit(Model model, HttpSession session) {
        shell(model, session, "article", "写文章", "保存为草稿后可提交审核");
        model.addAttribute("categories", categoryService.listEnabled());
        model.addAttribute("tags", tagService.listAll());
        return "articleEdit";
    }

    @GetMapping("/article/view")
    public String articleView(Model model, HttpSession session) {
        shell(model, session, "article", "文章预览", "以普通网页的方式完整阅读一篇内容");
        return "articleView";
    }

    @GetMapping("/audit")
    public String audit(Model model, HttpSession session) {
        shell(model, session, "audit", "待办审批", "两级审批：栏目编辑初审 → 总编终审；提交人不能审批自己的文章");
        model.addAttribute("myTasks", auditService.myTasks(currentUserId(session)));
        return "audit";
    }

    @GetMapping("/comment")
    public String comment(Model model, HttpSession session) {
        // 评论与举报是管理页：没有 comment:manage 的账号直接回首页
        if (!hasPerm(session, "comment:manage")) {
            return "redirect:/index";
        }
        shell(model, session, "comment", "评论与举报", "敏感词分两级：替换级替换为 ***，拦截级直接拒绝提交");
        return "comment";
    }

    @GetMapping("/attachment")
    public String attachment(Model model, HttpSession session) {
        shell(model, session, "attachment", "附件管理", "支持 PDF / 图片 / Office / ZIP，单文件不超过 10MB");
        return "attachment";
    }

    @GetMapping("/search")
    public String search(Model model, HttpSession session) {
        shell(model, session, "search", "标签与内容检索", "只展示已发布内容；标签字号按引用次数映射");
        model.addAttribute("tagCloud", tagService.cloud());
        return "search";
    }

    @GetMapping("/log")
    public String log(Model model, HttpSession session) {
        shell(model, session, "log", "操作日志", "由 AOP 切面自动记录：谁、什么时间、调了什么接口、耗时多久");
        return "log";
    }

    /**
     * 用户管理页。
     *
     * <p>菜单项本身要求 {@code user:manage}，没有该权限的账号连入口都看不到；
     * 页面内的"分配角色"按钮另外受 {@code user:assign} 控制，
     * 接口层由 {@code PermissionAspect} 兜底。
     */
    @GetMapping("/users")
    public String users(Model model, HttpSession session) {
        // 服务端也要拦一道：没有 user:manage 的账号直接回首页，
        // 不能只靠前端隐藏菜单（直接输 URL 也能绕过前端）
        if (!hasPerm(session, "user:manage")) {
            return "redirect:/index";
        }
        shell(model, session, "user", "用户管理", "查看后台账号并分配角色；角色决定该账号能调用哪些接口");
        return "user";
    }

    // ------------------------------------------------------------------
    // 内部工具
    // ------------------------------------------------------------------

    /**
     * 给页面准备公共数据：当前用户、按权限过滤后的菜单、页面标题。
     */
    private void shell(Model model, HttpSession session, String activeKey,
                       String title, String desc) {
        Object user = session == null ? null : session.getAttribute(LoginInterceptor.SESSION_USER);
        int userId = 0;
        String username = "";
        String realName = "";
        if (user instanceof com.campus.cms.entity.SysUser) {
            com.campus.cms.entity.SysUser u = (com.campus.cms.entity.SysUser) user;
            userId = u.getUserId() == null ? 0 : u.getUserId().intValue();
            username = u.getUsername();
            realName = u.getRealName() == null ? username : u.getRealName();
        }

        List<String> perms = userId > 0
                ? userService.permCodes((long) userId)
                : new ArrayList<>();
        if (perms == null) {
            perms = new ArrayList<>();
        }

        // 按权限过滤菜单：无权限的菜单项不进 HTML
        List<Map<String, Object>> menus = new ArrayList<>();
        for (String[] m : MENUS) {
            // 菜单按权限过滤：没有权限的项不输出到 HTML，手输地址也会被重定向
            String need = m[3];
            if (need != null && !perms.contains(need)) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("key", m[0]);
            item.put("text", m[1]);
            item.put("href", m[2]);
            item.put("active", m[0].equals(activeKey));
            menus.add(item);
        }

        model.addAttribute("menus", menus);
        // 静态资源版本号：每次重启都会变，避免前端代码改了浏览器还在用旧缓存
        model.addAttribute("buildVersion", com.campus.cms.common.BuildInfo.VERSION);
        model.addAttribute("activeKey", activeKey);
        model.addAttribute("pageTitle", title);
        model.addAttribute("pageDesc", desc);
        model.addAttribute("currentUser", realName);
        model.addAttribute("currentRoles", userService.roleCodes(userId > 0 ? (long) userId : 0L));
        model.addAttribute("perms", perms);
    }

    private boolean hasPerm(HttpSession session, String code) {
        Object user = session == null ? null : session.getAttribute(LoginInterceptor.SESSION_USER);
        if (!(user instanceof com.campus.cms.entity.SysUser)) {
            return false;
        }
        Long id = ((com.campus.cms.entity.SysUser) user).getUserId();
        List<String> perms = userService.permCodes(id);
        return perms != null && perms.contains(code);
    }

    private Long currentUserId(HttpSession session) {
        Object user = session == null ? null : session.getAttribute(LoginInterceptor.SESSION_USER);
        if (user instanceof com.campus.cms.entity.SysUser) {
            return ((com.campus.cms.entity.SysUser) user).getUserId();
        }
        return null;
    }

    /** 文章状态字典，供下拉框使用 */
    private List<Map<String, Object>> statusDict() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (int s = 0; s <= 5; s++) {
            Map<String, Object> item = new HashMap<>();
            item.put("code", s);
            item.put("name", ArticleStatus.name(s));
            list.add(item);
        }
        return list;
    }
}
