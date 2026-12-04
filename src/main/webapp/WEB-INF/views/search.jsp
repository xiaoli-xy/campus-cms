<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<html>
<head>
  <title>标签云 & 文章检索</title>
  <style>
    .tag-cloud { margin: 20px 0; }
    .tag {
      display: inline-block;
      padding: 6px 12px;
      margin: 4px;
      background: #409eff;
      color: white;
      border-radius: 15px;
      cursor: pointer;
    }
    .search-box { margin: 20px 0; }
    .result-item {
      padding: 10px;
      border-bottom: 1px solid #eee;
    }
  </style>
</head>
<body>
<h2>标签云</h2>
<div class="tag-cloud" id="tagCloud"></div>

<div class="search-box">
  <input type="text" id="keyword" placeholder="输入文章标题搜索">
  <button onclick="doSearch()">搜索</button>
</div>

<h3>搜索结果</h3>
<div id="searchResult"></div>

<script src="${pageContext.request.contextPath}/static/js/search.js"></script>
</body>
</html>
