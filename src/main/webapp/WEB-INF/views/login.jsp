<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>登录 · 校园资讯内容管理系统</title>
    <link rel="stylesheet" href="${ctx}/static/css/login.css">
</head>
<body>

<script>window.__CTX__ = '${ctx}';</script>

<div class="gate">

    <div class="frame">

        <header class="frame-head">
            <div class="stamp">校园资讯 · CMS</div>
            <h1 class="frame-title">内容管理系统</h1>
            <p class="frame-sub">投稿 · 两级审批 · 发布 · 下线</p>
        </header>

        <form id="loginForm" class="frame-body" autocomplete="off">

            <div class="line">
                <label for="username">账号</label>
                <input type="text" id="username" placeholder="请输入账号" required>
            </div>

            <div class="line">
                <label for="password">密码</label>
                <div class="line-pwd">
                    <input type="password" id="password" placeholder="请输入密码" required>
                    <button type="button" id="togglePwd">显示</button>
                </div>
            </div>

            <div class="line-aux">
                <label class="check">
                    <input type="checkbox" id="remember">
                    <span>记住账号</span>
                </label>
                <a href="#" id="fillDemo">填入测试账号</a>
            </div>

            <button type="submit" class="submit" id="loginBtn">登 录</button>

            <div class="line-aux" style="justify-content:center;margin-top:2px">
                <span style="color:#8a8a8a">还没有账号？</span>
                <a href="#" id="toRegister" style="margin-left:4px">注册一个</a>
            </div>
        </form>

        <%-- 注册表单：默认隐藏，点“注册一个”切换过来 --%>
        <form id="registerForm" class="frame-body" autocomplete="off" style="display:none">

            <div class="line">
                <label for="regUsername">账号</label>
                <input type="text" id="regUsername" placeholder="3~50 位，登录用" required>
            </div>

            <div class="line">
                <label for="regRealName">姓名</label>
                <input type="text" id="regRealName" placeholder="选填，用于显示">
            </div>

            <div class="line">
                <label for="regEmail">邮箱</label>
                <input type="text" id="regEmail" placeholder="选填，如 xxx@qq.com">
            </div>

            <div class="line">
                <label for="regPassword">密码</label>
                <div class="line-pwd">
                    <input type="password" id="regPassword" placeholder="至少 6 位" required>
                    <button type="button" id="regTogglePwd">显示</button>
                </div>
            </div>

            <div class="line">
                <label for="regPassword2">确认密码</label>
                <input type="password" id="regPassword2" placeholder="再输一次" required>
            </div>

            <button type="submit" class="submit" id="registerBtn">注 册</button>

            <div class="line-aux" style="justify-content:center;margin-top:2px">
                <span style="color:#8a8a8a">已有账号？</span>
                <a href="#" id="toLogin" style="margin-left:4px">返回登录</a>
            </div>
        </form>

        <footer class="frame-foot">
            <div class="foot-title">测试账号 · 密码均为 123456</div>
            <div class="foot-grid">
                <button type="button" class="demo-btn" data-user="admin">admin <span>管理员</span></button>
                <button type="button" class="demo-btn" data-user="editor1">editor1 <span>编辑</span></button>
                <button type="button" class="demo-btn" data-user="chief1">chief1 <span>总编</span></button>
                <button type="button" class="demo-btn" data-user="zhangsan">zhangsan <span>用户</span></button>
            </div>
        </footer>

    </div>

    <div class="gate-foot">
        JAVA 框架技术（一） · 课程项目 · SSM 架构
    </div>

</div>

<script src="${ctx}/static/lib/jquery3.7.1.js?v=${buildVersion}"></script>
<script src="${ctx}/static/lib/sweetalert2/sweetalert2.all.min.js?v=${buildVersion}"></script>
<script src="${ctx}/static/js/login.js?v=${buildVersion}"></script>
</body>
</html>
