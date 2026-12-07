<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageJs" value="articleView"/>
<%@ include file="common/layout-top.jsp" %>

<%-- 文章预览页：以普通网页的方式完整展示一篇内容，
     由 articleView.js 通过接口取数后渲染（不累加浏览量）。 --%>

<%@ include file="common/layout-bottom.jsp" %>
