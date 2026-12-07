<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<c:set var="pageJs" value="index"/>
<%@ include file="common/layout-top.jsp" %>

<%-- 首页由服务端渲染：统计数字、最新文章、我的待办全部是 JSTL 输出的，
     打开页面就有数据，不会先闪一下"加载中"。 --%>
<div class="page-head">
    <div>
        <h2 class="page-title">${pageTitle}</h2>
        <div class="page-desc">${pageDesc}</div>
    </div>
</div>

<div class="stat-grid">
    <div class="stat-card">
        <div class="stat-num">${overview.articleTotal}</div>
        <div class="stat-label">文章总数</div>
    </div>
    <div class="stat-card">
        <div class="stat-num">${overview.articlePublished}</div>
        <div class="stat-label">已发布</div>
    </div>
    <div class="stat-card">
        <div class="stat-num">${overview.articlePending + overview.articleReviewing}</div>
        <div class="stat-label">审批中</div>
    </div>
    <div class="stat-card">
        <div class="stat-num">${overview.commentTotal}</div>
        <div class="stat-label">正常评论</div>
    </div>
    <div class="stat-card">
        <div class="stat-num">${overview.reportPending}</div>
        <div class="stat-label">待处理举报</div>
    </div>
    <div class="stat-card">
        <div class="stat-num">${overview.attachmentTotal}</div>
        <div class="stat-label">附件总数</div>
    </div>
    <div class="stat-card">
        <div class="stat-num">${overview.categoryTotal}</div>
        <div class="stat-label">栏目数</div>
    </div>
    <div class="stat-card">
        <div class="stat-num">${overview.userTotal}</div>
        <div class="stat-label">用户数</div>
    </div>
</div>

<div class="chart-grid">
    <div class="card">
        <h3 class="card-title">文章状态分布</h3>
        <div id="chartStatus"><div class="loading">加载中…</div></div>
    </div>
    <div class="card">
        <h3 class="card-title">近 7 天发布量</h3>
        <div id="chartTrend"><div class="loading">加载中…</div></div>
    </div>
</div>

<div class="card">
    <h3 class="card-title">最新文章</h3>
    <c:choose>
        <c:when test="${empty latest}">
            <div class="empty">还没有文章</div>
        </c:when>
        <c:otherwise>
            <c:forEach var="a" items="${latest}">
                <div style="display:flex;justify-content:space-between;gap:10px;padding:7px 0;border-bottom:1px solid #ebe6db">
                    <span class="cell-title" style="flex:1;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">${a.title}</span>
                    <span class="cell-muted">${a.categoryName}</span>
                    <c:choose>
                        <c:when test="${a.status == 3}"><span class="badge-status badge-published">已发布</span></c:when>
                        <c:when test="${a.status == 1 or a.status == 2}"><span class="badge-status badge-pending">待审核</span></c:when>
                        <c:when test="${a.status == 4}"><span class="badge-status badge-rejected">已驳回</span></c:when>
                        <c:when test="${a.status == 5}"><span class="badge-status badge-offline">已下线</span></c:when>
                        <c:otherwise><span class="badge-status badge-draft">草稿</span></c:otherwise>
                    </c:choose>
                </div>
            </c:forEach>
        </c:otherwise>
    </c:choose>
</div>

<c:if test="${not empty myTasks}">
    <div class="card">
        <h3 class="card-title">我的待办</h3>
        <c:forEach var="t" items="${myTasks}">
            <div style="display:flex;justify-content:space-between;gap:10px;padding:7px 0;border-bottom:1px solid #ebe6db">
                <span class="cell-title" style="flex:1;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">${t.articleTitle}</span>
                <span class="cell-muted">${t.authorName} · ${t.nodeCode == 'CHIEF' ? '终审' : '初审'}</span>
            </div>
        </c:forEach>
        <div style="margin-top:12px">
            <a class="btn btn-primary btn-sm" href="${ctx}/audit">去处理（${fn:length(myTasks)}）</a>
        </div>
    </div>
</c:if>

<%-- 下面两块由 JS 通过 RESTful 接口异步加载 --%>
<div class="chart-grid">
    <div class="card">
        <h3 class="card-title">各栏目文章数</h3>
        <div id="dist"><div class="loading">加载中…</div></div>
    </div>
    <div class="card">
        <h3 class="card-title">附件下载排行</h3>
        <div id="top"><div class="loading">加载中…</div></div>
    </div>
</div>

<%@ include file="common/layout-bottom.jsp" %>
