<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageJs" value="articleEdit"/>
<%@ include file="common/layout-top.jsp" %>

<%-- 页面主体由 articleEdit.js 渲染：服务端先输出骨架（顶部栏 / 权限菜单），
     脚本再通过 RESTful 接口取数据填充内容区。 --%>

<%@ include file="common/layout-bottom.jsp" %>