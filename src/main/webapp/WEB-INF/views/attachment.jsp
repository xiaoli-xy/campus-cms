<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="pageJs" value="attachment"/>
<%@ include file="common/layout-top.jsp" %>

<div class="page-head">
    <div>
        <h2 class="page-title">${pageTitle}</h2>
        <div class="page-desc">${pageDesc}</div>
    </div>
</div>

<div class="card">
    <div class="toolbar">
        <input type="text" id="kw" class="form-input" placeholder="文件名 / 存储名关键词">
        <select id="secretFilter" class="form-input">
            <option value="">全部密级</option>
            <option value="0">公开</option>
            <option value="1">内部</option>
            <option value="2">机密</option>
        </select>
        <button class="btn btn-primary" id="btnSearch">查询</button>
        <label class="btn btn-outline" id="btnUploadLabel" style="position:relative;overflow:hidden">
            上传附件
            <input type="file" id="fileInput" style="position:absolute;inset:0;opacity:0;cursor:pointer">
        </label>
    </div>

    <div class="filter-tabs" style="margin:12px 0">
        <button class="pg-btn active" data-apply="0">附件列表</button>
        <button class="pg-btn" data-apply="1">下载授权申请</button>
    </div>

    <div id="attachList"><div class="loading">加载中…</div></div>
    <div id="applyList" style="display:none"></div>
</div>

<%@ include file="common/layout-bottom.jsp" %>
