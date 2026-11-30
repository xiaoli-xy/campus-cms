package com.campus.cms.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 登录请求体（公共模块）。
 *
 * <p>用 DTO + Bean Validation 而不是 {@code Map<String,String>}：
 * 字段约束写在类上，Controller 只需一个 {@code @Valid}，
 * 校验失败由全局异常处理统一转成 400 + 明确提示。
 */
public class LoginDTO {

    @NotBlank(message = "账号不能为空")
    @Size(max = 50, message = "账号长度不能超过 50")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 60, message = "密码长度需在 6 到 60 之间")
    private String password;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
