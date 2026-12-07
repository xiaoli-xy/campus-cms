<%--
    公共页头（被各页面通过 <%@ include file="common/layout-top.jsp" %> 静态包含）
    职责：输出 HTML 头部、顶部栏、按权限过滤后的侧边菜单，并打开 <main> 容器。

    注意：这里不写 <%@ page %> 指令，page 指令只能在每个页面文件里出现一次。
--%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>${pageTitle} · 校园资讯内容管理系统</title>
    <link rel="stylesheet" href="${ctx}/static/css/app.css?v=${buildVersion}">
</head>
<body>

<%-- 把上下文路径交给前端脚本，避免 JS 里硬编码 /api 前缀 --%>
<script>window.__CTX__ = '${ctx}';</script>

<div class="topbar">
    <div class="topbar-left">
        <span class="logo">CMS</span>
        <span class="app-name">校园资讯内容管理系统</span>
    </div>
    <div class="topbar-right">
        <span id="taskBadge" class="task-badge" style="display:none"></span>
        <span class="who">
            ${currentUser}（<c:forEach var="r" items="${currentRoles}" varStatus="st">${r}<c:if test="${not st.last}">/</c:if></c:forEach>）
        </span>
        <button class="btn-logout" id="btnLogout">退出</button>
    </div>
</div>

<div class="layout">
    <aside class="sidebar">
        <%-- 菜单由服务端按权限过滤：没有权限的菜单项根本不会输出到 HTML --%>
        <c:forEach var="m" items="${menus}">
            <a class="side-item<c:if test='${m.active}'> active</c:if>" href="${ctx}${m.href}">${m.text}</a>
        </c:forEach>
    </aside>

    <main class="main" id="main">
