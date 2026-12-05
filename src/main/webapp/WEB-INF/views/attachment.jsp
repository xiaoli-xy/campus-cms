<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>附件管理</title>
    <style>
        body { font-family: "Microsoft YaHei", sans-serif; background: #f7f7f9; }
        .box { max-width: 1100px; margin: 24px auto; padding: 0 16px; }
        .card { background: #fff; border: 1px solid #e3e3e3; border-radius: 8px; padding: 16px; margin-bottom: 20px; }
        .card h3 { margin: 0 0 12px; font-size: 16px; }
        table { width: 100%; border-collapse: collapse; font-size: 14px; }
        th, td { border-bottom: 1px solid #eee; padding: 8px 10px; text-align: left; }
        th { background: #fafafa; font-weight: 600; }
        .btn { padding: 4px 10px; border: 1px solid #ccc; background: #fff; border-radius: 4px; cursor: pointer; font-size: 13px; }
        .btn:hover { background: #f2f2f2; }
        .btn-primary { background: #0d6efd; border-color: #0d6efd; color: #fff; }
        .btn-danger { color: #dc3545; border-color: #dc3545; }
        .tag-secret { color: #dc3545; font-weight: 600; }
        .muted { color: #888; }
        .row { display: flex; gap: 12px; align-items: center; flex-wrap: wrap; }
        .frozen { color: #999; text-decoration: line-through; }
    </style>
</head>
<body>
<div class="box">
    <h2>附件管理</h2>

    <div class="card">
        <h3>上传新附件</h3>
        <form id="uploadForm" class="row">
            <input type="file" name="file" id="fileInput" required>
            <label>密级：
                <select name="secretLevel" id="secretLevel">
                    <option value="0">公开</option>
                    <option value="1" selected>内部（登录可下）</option>
                    <option value="2">机密（需申请审批）</option>
                </select>
            </label>
            <label>关联文章ID（可空）：<input type="number" name="articleId" id="articleId" style="width:90px"></label>
            <button type="submit" class="btn btn-primary">上传</button>
            <span class="muted">允许 jpg / png / jpeg / pdf / doc / docx，单文件 ≤ 10MB</span>
        </form>
    </div>

    <div class="card">
        <h3>附件列表 <button class="btn" id="btnRefresh" style="float:right">刷新</button></h3>
        <table>
            <thead>
            <tr>
                <th>ID</th>
                <th>原始文件名</th>
                <th>大小</th>
                <th>密级</th>
                <th>下载次数</th>
                <th>上传时间</th>
                <th>操作</th>
            </tr>
            </thead>
            <tbody id="attTableBody">
            <tr><td colspan="7" class="muted">加载中…</td></tr>
            </tbody>
        </table>
    </div>

    <div class="card">
        <h3>下载授权申请 <button class="btn" id="btnRefreshApply" style="float:right">刷新</button></h3>
        <table>
            <thead>
            <tr>
                <th>申请ID</th>
                <th>附件ID</th>
                <th>申请人ID</th>
                <th>理由</th>
                <th>状态</th>
                <th>授权到期</th>
                <th>操作</th>
            </tr>
            </thead>
            <tbody id="applyTableBody">
            <tr><td colspan="7" class="muted">加载中…</td></tr>
            </tbody>
        </table>
    </div>
</div>

<script>
    // 上下文路径由服务端注入，避免写死 /campus-cms
    window.CTX = "${pageContext.request.contextPath}";
</script>
<script src="${pageContext.request.contextPath}/static/lib/jquery3.7.1.js"></script>
<script src="${pageContext.request.contextPath}/static/js/attachment.js"></script>
</body>
</html>