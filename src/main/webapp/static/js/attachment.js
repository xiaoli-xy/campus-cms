/**
 * 附件管理页面脚本（丙 · M5）
 * 所有请求都加 window.CTX 前缀，适配 /campus-cms 这类非根上下文。
 */
$(function () {
    var CTX = window.CTX || "";

    function esc(s) {
        if (s === null || s === undefined) return "";
        return String(s).replace(/[&<>"']/g, function (c) {
            return {"&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"}[c];
        });
    }

    function levelText(level) {
        if (level === 2) return '<span class="tag-secret">机密</span>';
        if (level === 1) return "内部";
        return "公开";
    }

    function sizeText(size) {
        if (!size && size !== 0) return "";
        if (size < 1024) return size + " B";
        if (size < 1024 * 1024) return (size / 1024).toFixed(1) + " KB";
        return (size / 1024 / 1024).toFixed(1) + " MB";
    }

    function timeText(t) {
        return t ? String(t).replace("T", " ").substring(0, 19) : "";
    }

    // ---------------- 附件列表 ----------------
    function loadAttachmentList() {
        $.get(CTX + "/attachment/list", function (list) {
            if (!list || list.length === 0) {
                $("#attTableBody").html('<tr><td colspan="7" class="muted">暂无附件</td></tr>');
                return;
            }
            var html = "";
            list.forEach(function (item) {
                var nameCls = item.status === 0 ? ' class="frozen"' : "";
                html += "<tr>" +
                    "<td>" + item.attachmentId + "</td>" +
                    "<td" + nameCls + ">" + esc(item.originName) + "</td>" +
                    "<td>" + sizeText(item.fileSize) + "</td>" +
                    "<td>" + levelText(item.secretLevel) + "</td>" +
                    "<td>" + (item.downloadCount || 0) + "</td>" +
                    "<td>" + timeText(item.createTime) + "</td>" +
                    "<td>" +
                    '<button class="btn btn-download" data-id="' + item.attachmentId + '">下载</button> ' +
                    (item.secretLevel === 2
                        ? '<button class="btn btn-apply" data-id="' + item.attachmentId + '">申请授权</button> '
                        : "") +
                    '<button class="btn btn-danger btn-delete" data-id="' + item.attachmentId + '">删除</button>' +
                    "</td>" +
                    "</tr>";
            });
            $("#attTableBody").html(html);
        }).fail(function (xhr) {
            $("#attTableBody").html('<tr><td colspan="7" class="muted">加载失败：' + esc(xhr.status) + '</td></tr>');
        });
    }

    // 全局异常处理返回的是 HTTP 200 + {code,message}，成功分支里也要判 code
    function errMsg(res, fallback) {
        if (res && typeof res === "object" && res.code && res.code !== 200) {
            return res.message || fallback;
        }
        return null;
    }

    // ---------------- 上传 ----------------
    $("#uploadForm").submit(function (e) {
        e.preventDefault();
        var input = document.getElementById("fileInput");
        if (!input.files || input.files.length === 0) {
            alert("请先选择文件");
            return;
        }
        var fd = new FormData();
        fd.append("file", input.files[0]);
        fd.append("secretLevel", $("#secretLevel").val());
        var articleId = $("#articleId").val();
        if (articleId) {
            fd.append("articleId", articleId);
        }
        $.ajax({
            url: CTX + "/attachment/upload",
            type: "POST",
            data: fd,
            processData: false,
            contentType: false,
            success: function (res) {
                var err = errMsg(res, "上传失败");
                if (err) {
                    alert("上传失败：" + err);
                    return;
                }
                if (res && res.attachmentId) {
                    alert("上传成功：ID " + res.attachmentId + "，" + res.originName +
                        (res.md5 ? "\nMD5：" + res.md5 : ""));
                } else {
                    alert("上传失败");
                }
                $("#uploadForm")[0].reset();
                loadAttachmentList();
            },
            error: function (xhr) {
                alert("上传失败：" + (xhr.responseJSON && xhr.responseJSON.message ? xhr.responseJSON.message : xhr.status));
            }
        });
    });

    // ---------------- 下载 ----------------
    $("#attTableBody").on("click", ".btn-download", function () {
        var id = $(this).data("id");
        // 走新窗口，让浏览器自己处理 Response 的文件流与中文文件名
        window.open(CTX + "/attachment/" + id + "/download");
    });

    // ---------------- 申请授权 ----------------
    $("#attTableBody").on("click", ".btn-apply", function () {
        var id = $(this).data("id");
        var reason = prompt("请输入申请理由（至少 5 个字）：");
        if (!reason) return;
        $.ajax({
            url: CTX + "/attachment/" + id + "/apply",
            type: "POST",
            data: {reason: reason},
            success: function (msg) {
                var err = errMsg(msg, "提交失败");
                if (err) {
                    alert("提交失败：" + err);
                    return;
                }
                alert(typeof msg === "string" ? msg : "申请已提交");
                loadApplyList();
            },
            error: function (xhr) {
                alert("提交失败：" + (xhr.responseJSON && xhr.responseJSON.message ? xhr.responseJSON.message : xhr.status));
            }
        });
    });

    // ---------------- 删除 ----------------
    $("#attTableBody").on("click", ".btn-delete", function () {
        var id = $(this).data("id");
        if (!confirm("确定逻辑删除附件 " + id + " 吗？")) return;
        $.ajax({
            url: CTX + "/attachment/" + id,
            type: "DELETE",
            success: function () {
                loadAttachmentList();
            },
            error: function (xhr) {
                alert("删除失败：" + xhr.status);
            }
        });
    });

    // ---------------- 申请列表 ----------------
    function statusText(s) {
        if (s === 0) return "待审批";
        if (s === 1) return '<span style="color:#198754">已通过</span>';
        return '<span style="color:#dc3545">已驳回</span>';
    }

    function loadApplyList() {
        $.get(CTX + "/attachment/applies", function (arr) {
            if (!arr || arr.length === 0) {
                $("#applyTableBody").html('<tr><td colspan="7" class="muted">暂无申请</td></tr>');
                return;
            }
            var html = "";
            arr.forEach(function (a) {
                html += "<tr>" +
                    "<td>" + a.applyId + "</td>" +
                    "<td>" + a.attachmentId + "</td>" +
                    "<td>" + (a.applicantId === null ? "" : a.applicantId) + "</td>" +
                    "<td>" + esc(a.reason) + "</td>" +
                    "<td>" + statusText(a.status) + "</td>" +
                    "<td>" + timeText(a.expireTime) + "</td>" +
                    "<td>" +
                    (a.status === 0
                        ? '<button class="btn btn-pass" data-id="' + a.applyId + '">通过</button> ' +
                          '<button class="btn btn-danger btn-reject" data-id="' + a.applyId + '">驳回</button>'
                        : '<span class="muted">已处理</span>') +
                    "</td>" +
                    "</tr>";
            });
            $("#applyTableBody").html(html);
        }).fail(function (xhr) {
            $("#applyTableBody").html('<tr><td colspan="7" class="muted">加载失败：' + esc(xhr.status) + '</td></tr>');
        });
    }

    function audit(applyId, status) {
        $.ajax({
            // 参数必须放 query string：Servlet 规范只对 POST 解析表单体，
            // PUT + 表单体会让 @RequestParam 取不到值（MissingServletRequestParameterException）
            url: CTX + "/attachment/applies/" + applyId + "?status=" + status,
            type: "PUT",
            success: function (msg) {
                var err = errMsg(msg, "审批失败");
                if (err) {
                    alert("审批失败：" + err);
                    return;
                }
                alert(typeof msg === "string" ? msg : "已处理");
                loadApplyList();
            },
            error: function (xhr) {
                alert("审批失败：" + (xhr.responseJSON && xhr.responseJSON.message ? xhr.responseJSON.message : xhr.status));
            }
        });
    }

    $("#applyTableBody").on("click", ".btn-pass", function () {
        audit($(this).data("id"), 1);
    });

    $("#applyTableBody").on("click", ".btn-reject", function () {
        audit($(this).data("id"), 2);
    });

    $("#btnRefresh").click(loadAttachmentList);
    $("#btnRefreshApply").click(loadApplyList);

    loadAttachmentList();
    loadApplyList();
});