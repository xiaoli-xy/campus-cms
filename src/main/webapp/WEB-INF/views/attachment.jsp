<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<html>
<head>
    <meta charset="UTF-8">
    <title>附件管理</title>
    <link rel="stylesheet" href="/static/css/common.css">
</head>
<body>
<div class="container">
    <h2>附件管理</h2>

    <%--上传表单--%>
    <div class="upload-box">
        <h4>上传新附件</h4>
        <form id="uploadForm" enctype="multipart/form-data">
            <input type="file" name="file" id="fileInput"/>
            <br>
            <label>密级：
                <select name="secretLevel">
                    <option value="0">普通文件</option>
                    <option value="1">机密文件</option>
                </select>
            </label>
            <br>
            <textarea name="remark" placeholder="填写备注"></textarea>
            <br>
            <button type="submit">上传</button>
        </form>
    </div>

    <hr>

    <%--附件列表--%>
    <h4>附件列表</h4>
    <table border="1" cellpadding="6" cellspacing="0">
        <thead>
        <tr>
            <th>ID</th>
            <th>原始文件名</th>
            <th>密级</th>
            <th>上传时间</th>
            <th>备注</th>
            <th>操作</th>
        </tr>
        </thead>
        <tbody id="attTableBody">
        </tbody>
    </table>

    <hr>
    <h4>下载授权申请列表</h4>
    <table border="1" cellpadding="6" cellspacing="0">
        <thead>
        <tr>
            <th>申请ID</th>
            <th>附件ID</th>
            <th>申请人ID</th>
            <th>状态</th>
            <th>申请理由</th>
            <th>操作</th>
        </tr>
        </thead>
        <tbody id="applyTableBody">
        </tbody>
    </table>
</div>

<script src="/static/js/jquery‑3.6.0.min.js"></script>
<script src="/static/js/attachment.js"></script>
</body>
</html>
