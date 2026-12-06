<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageJs" value="user"/>
<%@ include file="common/layout-top.jsp" %>

<%-- 页面主体由 user.js 渲染：服务端先输出骨架（顶部栏 / 权限菜单），
     脚本再通过 /api/users/** 取用户列表与角色字典。 --%>

<%@ include file="common/layout-bottom.jsp" %>
