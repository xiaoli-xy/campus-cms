<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageJs" value="search"/>
<%@ include file="common/layout-top.jsp" %>

<div class="page-head">
    <div>
        <h2 class="page-title">${pageTitle}</h2>
        <div class="page-desc">${pageDesc}</div>
    </div>
</div>

<div class="card">
    <div class="toolbar">
        <input type="text" id="kw" class="form-input" placeholder="标题 / 摘要 / 正文关键词">
        <select id="tagFilter" class="form-input"><option value="">全部标签</option></select>
        <button class="btn btn-primary" id="btnSearch">检索</button>
    </div>

    <h3 class="card-title">标签云</h3>
    <div id="tagCloud" class="tag-cloud"></div>
</div>

<div class="card">
    <h3 class="card-title">检索结果</h3>
    <div id="resultList"><div class="loading">加载中…</div></div>
</div>

<%@ include file="common/layout-bottom.jsp" %>
