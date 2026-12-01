package com.campus.cms.controller;

import com.campus.cms.annotation.OperationLog;
import com.campus.cms.common.Result;
import com.campus.cms.context.UserContext;
import com.campus.cms.dto.LoginDTO;
import com.campus.cms.dto.RegisterDTO;
import com.campus.cms.entity.SysUser;
import com.campus.cms.interceptor.LoginInterceptor;
import com.campus.cms.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.validation.Valid;
import java.util.Map;

/**
 * 登录 / 注册 / 退出（公共模块）。
 *
 * <p>这四个接口是唯一不需要登录就能调的，在 {@code SpringMvcConfig} 的
 * 拦截器放行清单里显式排除。
 */
@RestController
@RequestMapping("/api/user")
public class AuthController {

    @Autowired
    private UserService userService;

    /**
     * 登录。
     *
     * <p>登录成功后把用户放进 session；用户信息里不含密码与盐。
     * 换 session 而不复用旧 session，是为了防会话固定攻击（Session Fixation）。
     */
    @PostMapping("/login")
    @OperationLog(value = "用户登录", saveParams = false)
    public Result<SysUser> login(@Valid @RequestBody LoginDTO dto, HttpServletRequest request) {
        SysUser user = userService.login(dto.getUsername(), dto.getPassword());

        // 防会话固定：先废弃旧 session，再建新的
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setAttribute(LoginInterceptor.SESSION_USER, user);

        return Result.ok("登录成功", user);
    }

    /**
     * 注册。新用户默认 USER 角色。
     */
    @PostMapping("/register")
    @OperationLog(value = "用户注册", saveParams = false)
    public Result<Void> register(@Valid @RequestBody RegisterDTO dto) {
        userService.register(dto.getUsername(), dto.getPassword(), dto.getRealName(), dto.getEmail());
        return Result.ok("注册成功，请登录", null);
    }

    /**
     * 退出登录：让 session 失效。
     */
    @PostMapping("/logout")
    @OperationLog("退出登录")
    public Result<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return Result.ok();
    }

    /**
     * 当前登录用户 + 角色 + 权限码。
     *
     * <p>前端拿到 {@code perms} 后控制按钮是否显示；
     * 注意这只是体验优化，真正的拦截在 {@code PermissionAspect} 里。
     */
    @GetMapping("/current")
    public Result<Map<String, Object>> current() {
        Long userId = UserContext.getUserId();
        return Result.ok(userService.currentInfo(userId));
    }
}
