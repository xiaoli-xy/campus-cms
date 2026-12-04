$(function () {
    // 加载附件列表
    function loadAttachmentList() {
        $.get("/attachment/list", function (list) {
            let html = "";
            list.forEach(item => {
                let levelText = item.secretLevel === 1 ? "机密" : "普通";
                html += `<tr>
                    <td>${item.attachmentId}</td>
                    <td>${item.fileName}</td>
                    <td>${levelText}</td>
                    <td>${item.uploadTime || ""}</td>
                    <td>${item.remark || ""}</td>
                    <td>
                        <button class="btn‑download" data‑id="${item.attachmentId}" data‑level="${item.secretLevel}">下载</button>
                        ${item.secretLevel === 1 ? `<button class="btn‑apply" data‑aid="${item.attachmentId}">申请下载</button>` : ""}
                    </td>
                </tr>`;
            });
            $("#attTableBody").html(html);
        });
    }

    // 上传提交
    $("#uploadForm").submit(function (e) {
        e.preventDefault();
        let formData = new FormData(this);
        $.ajax({
            url: "/attachment/upload",
            type: "POST",
            data: formData,
            processData: false,
            contentType: false,
            success: function (res) {
                alert(res);
                loadAttachmentList();
            }
        })
    });

    // 下载按钮
    $("#attTableBody").on("click", ".btn‑download", function () {
        let attId = $(this).data("id");
        window.open(`/attachment/download/${attId}`);
    });

    // 提交密级文件下载申请
    $("#attTableBody").on("click", ".btn‑apply", function () {
        let attId = $(this).data("aid");
        let reason = prompt("输入申请理由：");
        if (!reason) return;
        $.ajax({
            url: "/attachment/apply",
            method: "POST",
            contentType: "application/json",
            data: JSON.stringify({
                attachmentId: attId,
                applyReason: reason
            }),
            success: function (msg) {
                alert(msg);
                loadApplyList();
            }
        })
    });

    // 加载申请列表
    function loadApplyList() {
        // 这里简单演示；真实项目后端需要写查询全部申请的接口
        $.get("/attachment/listApply", function (arr) {
            let html = "";
            arr.forEach(a => {
                let statusStr;
                if (a.applyStatus === 0) statusStr = "待审核";
                else if (a.applyStatus === 1) statusStr = "已通过";
                else statusStr = "已拒绝";

                html += `<tr>
                    <td>${a.applyId}</td>
                    <td>${a.attachmentId}</td>
                    <td>${a.applyUserId}</td>
                    <td>${statusStr}</td>
                    <td>${a.applyReason}</td>
                    <td>
                        ${a.applyStatus === 0 ?
                    `<button class="btn‑pass" data‑applyid="${a.applyId}">通过</button>
                     <button class="btn‑reject" data‑applyid="${a.applyId}">拒绝</button>`
                    : ""}
                    </td>
                </tr>`
            });
            $("#applyTableBody").html(html);
        })
    }

    // 审核通过
    $("#applyTableBody").on("click", ".btn‑pass", function () {
        let applyId = $(this).data("applyid");
        $.ajax({
            url: "/attachment/audit",
            method: "POST",
            contentType: "application/json",
            data: JSON.stringify({
                applyId: applyId,
                applyStatus: 1
            }),
            success: function (msg) {
                alert(msg);
                loadApplyList();
            }
        })
    });

    // 审核拒绝
    $("#applyTableBody").on("click", ".btn‑reject", function () {
        let applyId = $(this).data("applyid");
        $.ajax({
            url: "/attachment/audit",
            method: "POST",
            contentType: "application/json",
            data: JSON.stringify({
                applyId: applyId,
                applyStatus: 2
            }),
            success: function (msg) {
                alert(msg);
                loadApplyList();
            }
        })
    });

    loadAttachmentList();
    loadApplyList();
})
