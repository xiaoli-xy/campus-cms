<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>标签云 &amp; 文章检索</title>
    <style>
        body { font-family: "Microsoft YaHei", sans-serif; background: #f7f7f9; }
        .box { max-width: 900px; margin: 24px auto; padding: 0 16px; }
        .card { background: #fff; border: 1px solid #e3e3e3; border-radius: 8px; padding: 16px; margin-bottom: 20px; }
        .tag-cloud { margin: 8px 0; }
        .tag {
            display: inline-block; padding: 6px 12px; margin: 4px;
            background: #e8f1ff; color: #0d6efd; border: 1px solid #b9d4ff;
            border-radius: 15px; cursor: pointer; font-size: 14px;
        }
        .tag:hover, .tag.active { background: #0d6efd; color: #fff; }
        .tag .count { opacity: .7; font-size: 12px; margin-left: 4px; }
        .search-box { margin: 8px 0; display: flex; gap: 8px; }
        .search-box input { flex: 1; padding: 8px 10px; border: 1px solid #ccc; border-radius: 4px; }
        .search-box button { padding: 8px 18px; border: 0; border-radius: 4px; background: #0d6efd; color: #fff; cursor: pointer; }
        .result-item { padding: 8px 4px; border-bottom: 1px dashed #eee; font-size: 14px; }
        .r-title { color: #222; }
        .r-sum { color: #888; font-size: 12px; margin-top: 2px; }
        .muted { color: #888; font-size: 13px; }
    </style>
</head>
<body>
<div class="box">
    <h2>标签云</h2>
    <div class="card">
        <div class="tag-cloud" id="tagCloud"><span class="muted">加载中…</span></div>
    </div>

    <h2>文章检索</h2>
    <div class="card">
        <div class="search-box">
            <input type="text" id="keyword" placeholder="输入标题关键词，或直接点上方标签按标签检索">
            <button id="btnSearch">搜索</button>
        </div>
        <div class="muted" id="searchTip"></div>
        <div id="searchResult"></div>
    </div>
</div>

<script>
    // 服务端注入上下文路径，静态 js 里的 EL 是不会被解析的
    window.CTX = "${pageContext.request.contextPath}";
</script>
<script src="${pageContext.request.contextPath}/static/lib/jquery3.7.1.js"></script>
<script src="${pageContext.request.contextPath}/static/js/search.js"></script>
</body>
</html>