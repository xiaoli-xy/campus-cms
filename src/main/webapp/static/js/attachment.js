/**
 * 附件管理（丙·M5 附件管理）
 *
 * 上传：大小 / 类型 / UUID 重命名 / 按日期分目录 / MD5 秒传
 * 下载：密级校验 + 越权防护 + 中文文件名
 * 机密件：申请 → 审批 → 30 分钟时效令牌
 */
(function () {
    'use strict';

    var tab = 'list';
    var state = {page: 1, size: 10, keyword: '', secretLevel: ''};
    var applyState = {page: 1, size: 10, status: ''};
    var allowedText = '';

    App.init().then(function () {
        App.bindShell();
        var $main = App.main();

        $main.html(
            '<div class="page-head"><div>'
            + '<h2 class="page-title">附件管理</h2>'
            + '<div class="page-desc" id="extHint">支持 PDF / 图片 / Office / ZIP，单文件不超过 10MB</div>'
            + '</div></div>'

            + '<div class="card">'
            + '  <h3 class="card-title">上传附件</h3>'
            + '  <div class="form-row">'
            + '    <div class="field" style="flex:0 0 320px"><label>选择文件 *</label>'
            + '      <input type="file" id="fFile"></div>'
            + '    <div class="field"><label>密级</label>'
            + '      <select id="fLevel">'
            + '        <option value="0">公开（登录即可下载）</option>'
            + '        <option value="1">内部（仅本人或管理员）</option>'
            + '        <option value="2">机密（需申请授权）</option>'
            + '      </select></div>'
            + '    <div class="field"><label>关联文章ID</label>'
            + '      <input id="fArticle" type="number" placeholder="可选"></div>'
            + '    <div class="field" style="justify-content:flex-end">'
            + '      <button class="btn btn-primary" id="btnUpload">开始上传</button></div>'
            + '  </div>'
            + '</div>'

            + '<div class="card">'
            + '  <div class="toolbar">'
            + '    <button class="btn btn-primary" data-tab="list">附件列表</button>'
            + '    <button class="btn" data-tab="applies">授权申请</button>'
            + '    <span class="spacer"></span>'
            + '    <button class="btn btn-sm" id="btnRefresh">刷新</button>'
            + '  </div>'
            + '  <div id="filterBox"></div>'
            + '  <div id="contentBox"><div class="loading">加载中…</div></div>'
            + '  <div id="pagerBox"></div>'
            + '</div>'
        );

        $main.find('button[data-tab]').on('click', function () {
            tab = $(this).data('tab');
            $main.find('button[data-tab]').removeClass('btn-primary').addClass('btn');
            $(this).removeClass('btn').addClass('btn-primary');
            render();
        });

        $('#btnRefresh').on('click', render);
        $('#btnUpload').on('click', upload);

        loadExtensions();
        render();
    }).catch(function () { });

    function loadExtensions() {
        App.get('/attachments/allowed-extensions').then(function (d) {
            allowedText = d.text;
            $('#extHint').text('支持 ' + d.text + '，单文件不超过 10MB');
            $('#fFile').attr('accept', d.list.map(function (e) { return '.' + e; }).join(','));
        });
    }

    // ================================================================
    // 上传
    // ================================================================

    function upload() {
        var input = document.getElementById('fFile');
        if (!input.files || input.files.length === 0) {
            App.err({message: '请先选择文件'});
            return;
        }
        var file = input.files[0];

        // 前端先挡一道（体验优化），服务端还会完整再校验一次
        var ext = file.name.split('.').pop().toLowerCase();
        if (allowedText && allowedText.indexOf(ext) < 0) {
            App.err({message: '不支持的文件类型：.' + ext});
            return;
        }
        if (file.size > 10 * 1024 * 1024) {
            App.err({message: '文件超过 10MB，请压缩后再上传'});
            return;
        }

        var form = new FormData();
        form.append('file', file);
        form.append('secretLevel', $('#fLevel').val());
        var articleId = $.trim($('#fArticle').val());
        if (articleId) { form.append('articleId', articleId); }

        $('#btnUpload').prop('disabled', true).text('上传中…');

        $.ajax({
            url: App.api('/attachments/upload'),
            type: 'POST',
            data: form,
            processData: false,
            contentType: false,
            dataType: 'json'
        }).then(function (res) {
            if (res && res.code === 200) {
                App.ok('上传成功');
                input.value = '';
                $('#fArticle').val('');
                if (tab !== 'list') { tab = 'list'; }
                render();
            } else {
                App.err(res);
            }
        }, function (xhr) {
            App.err(xhr.responseJSON || {message: '上传失败'});
        }).always(function () {
            $('#btnUpload').prop('disabled', false).text('开始上传');
        });
    }

    // ================================================================
    // 渲染
    // ================================================================

    function render() {
        $('#pagerBox').empty();
        $('#filterBox').empty();
        if (tab === 'list') { renderFilter(); loadList(); }
        else { renderApplyFilter(); loadApplies(); }
    }

    function renderFilter() {
        $('#filterBox').html(
            '<div class="toolbar">'
            + '  <div class="field"><label>文件名关键词</label>'
            + '    <input id="afKeyword" type="text" placeholder="原始文件名"></div>'
            + '  <div class="field"><label>密级</label>'
            + '    <select id="afLevel"><option value="">全部</option>'
            + '      <option value="0">公开</option><option value="1">内部</option><option value="2">机密</option>'
            + '    </select></div>'
            + '  <button class="btn btn-primary" id="btnAfSearch">查询</button>'
            + '</div>'
        );
        $('#btnAfSearch').on('click', function () {
            state.page = 1;
            state.keyword = $.trim($('#afKeyword').val());
            state.secretLevel = $('#afLevel').val();
            loadList();
        });
    }

    function loadList() {
        var params = {page: state.page, size: state.size};
        if (state.keyword) { params.keyword = state.keyword; }
        if (state.secretLevel !== '') { params.secretLevel = state.secretLevel; }

        App.get('/attachments', params).then(function (d) {
            var rows = (d.records || []).map(function (a) {
                var levelCls = a.secretLevel === 2 ? 'badge-rejected'
                    : (a.secretLevel === 1 ? 'badge-pending' : 'badge-published');

                var actions = '<button class="btn btn-sm" data-act="download" data-id="' + a.attachmentId + '">下载</button> ';
                if (a.secretLevel === 2 && App.user && String(a.uploaderId) !== String(App.user.userId)) {
                    actions += '<button class="btn btn-sm" data-act="apply" data-id="' + a.attachmentId + '">申请授权</button> ';
                }
                if (App.hasPerm('attachment:approve')) {
                    actions += '<button class="btn btn-sm" data-act="toggle" data-id="' + a.attachmentId
                        + '" data-status="' + (a.status === 1 ? 0 : 1) + '">'
                        + (a.status === 1 ? '冻结' : '解冻') + '</button> ';
                    actions += '<button class="btn btn-danger btn-sm" data-act="del" data-id="' + a.attachmentId + '">删除</button>';
                }

                return '<tr>'
                    + '<td><div class="cell-title">' + App.escape(a.originName) + '</div>'
                    + '<div class="cell-muted">' + App.fmtSize(a.fileSize) + ' · ' + App.escape(a.ext)
                    + (a.md5 ? ' · MD5 ' + App.escape(a.md5.substring(0, 8)) + '…' : '') + '</div></td>'
                    + '<td><span class="badge-status ' + levelCls + '">' + App.secretName(a.secretLevel) + '</span></td>'
                    + '<td>' + App.escape(a.uploaderName || '-') + '</td>'
                    + '<td class="cell-muted">' + (a.articleTitle ? App.escape(a.articleTitle) : '-') + '</td>'
                    + '<td>' + a.downloadCount + '</td>'
                    + '<td>' + (a.status === 1
                        ? '<span class="badge-status badge-published">正常</span>'
                        : '<span class="badge-status badge-offline">已冻结</span>') + '</td>'
                    + '<td style="white-space:nowrap">' + actions + '</td>'
                    + '</tr>';
            }).join('');

            if (!rows) {
                $('#contentBox').html('<div class="empty">还没有附件，先在上方上传一个</div>');
                return;
            }
            $('#contentBox').html(
                '<div class="table-wrap"><table class="data-table">'
                + '<thead><tr><th>文件</th><th>密级</th><th>上传人</th><th>关联文章</th><th>下载</th><th>状态</th><th>操作</th></tr></thead>'
                + '<tbody>' + rows + '</tbody></table></div>'
            );

            $('#contentBox').find('button[data-act]').on('click', function () {
                var act = $(this).data('act');
                var id = $(this).data('id');
                if (act === 'download') { download(id); }
                if (act === 'apply') { applyDownload(id); }
                if (act === 'toggle') { toggle(id, $(this).data('status')); }
                if (act === 'del') { remove(id); }
            });

            $('#pagerBox').empty().append(App.pager(d, function (p) {
                state.page = p;
                loadList();
            }));
        }).catch(function (e) {
            $('#contentBox').html('<div class="empty">' + App.escape(e.message) + '</div>');
        });
    }

    /**
     * 下载：用 <a> 触发，让浏览器自己处理 Content-Disposition。
     * 不用 Ajax —— Ajax 拿不到文件流，还会把二进制当文本解析。
     */
    function download(id) {
        window.location.href = App.api('/attachments/' + id + '/download');
    }

    function applyDownload(id) {
        App.prompt('申请下载授权', '请填写申请理由（审批通过后 30 分钟内可下载）').then(function (reason) {
            if (reason === null) { return; }
            if (!$.trim(reason)) {
                App.err({message: '请填写申请理由'});
                return;
            }
            App.post('/attachments/' + id + '/apply', {reason: $.trim(reason)}).then(function () {
                App.ok('申请已提交，等待管理员审批');
            }).catch(App.err);
        });
    }

    function toggle(id, status) {
        App.put('/attachments/' + id + '/status?status=' + status).then(function () {
            App.ok(status === 1 ? '已解冻' : '已冻结');
            loadList();
        }).catch(App.err);
    }

    function remove(id) {
        App.confirm('删除后附件不再可下载（磁盘文件保留用于秒传），确定？').then(function (yes) {
            if (!yes) { return; }
            App.del('/attachments/' + id).then(function () {
                App.ok('已删除');
                loadList();
            }).catch(App.err);
        });
    }

    // ================================================================
    // 授权申请
    // ================================================================

    function renderApplyFilter() {
        $('#filterBox').html(
            '<div class="toolbar">'
            + '  <div class="field"><label>状态</label>'
            + '    <select id="lfStatus"><option value="">全部</option>'
            + '      <option value="0">待审批</option><option value="1">已通过</option><option value="2">已驳回</option>'
            + '    </select></div>'
            + '  <button class="btn btn-primary" id="btnLfSearch">查询</button>'
            + '</div>'
        );
        $('#btnLfSearch').on('click', function () {
            applyState.page = 1;
            applyState.status = $('#lfStatus').val();
            loadApplies();
        });
    }

    function loadApplies() {
        if (!App.hasPerm('attachment:approve')) {
            $('#contentBox').html('<div class="empty">当前账号没有下载授权审批权限</div>');
            return;
        }
        var params = {page: applyState.page, size: applyState.size};
        if (applyState.status !== '') { params.status = applyState.status; }

        App.get('/attachments/applies', params).then(function (d) {
            var rows = (d.records || []).map(function (a) {
                var badge = a.status === 0
                    ? '<span class="badge-status badge-pending">待审批</span>'
                    : (a.status === 1
                        ? '<span class="badge-status badge-published">已通过</span>'
                        : '<span class="badge-status badge-rejected">已驳回</span>');
                var expire = a.status === 1 ? App.fmtTime(a.expireTime) : '-';
                var actions = a.status === 0
                    ? '<button class="btn btn-primary btn-sm" data-act="pass" data-id="' + a.applyId + '">通过</button> '
                    + '<button class="btn btn-danger btn-sm" data-act="reject" data-id="' + a.applyId + '">驳回</button>'
                    : '';

                return '<tr>'
                    + '<td class="cell-title">' + App.escape(a.attachmentName || '-') + '</td>'
                    + '<td>' + App.escape(a.applicantName || '-') + '</td>'
                    + '<td>' + App.escape(a.reason) + '</td>'
                    + '<td>' + badge + '</td>'
                    + '<td class="cell-muted">' + expire + '</td>'
                    + '<td style="white-space:nowrap">' + actions + '</td>'
                    + '</tr>';
            }).join('');

            if (!rows) {
                $('#contentBox').html('<div class="empty">暂无授权申请</div>');
                return;
            }
            $('#contentBox').html(
                '<div class="table-wrap"><table class="data-table">'
                + '<thead><tr><th>附件</th><th>申请人</th><th>理由</th><th>状态</th><th>授权有效期</th><th>操作</th></tr></thead>'
                + '<tbody>' + rows + '</tbody></table></div>'
            );

            $('#contentBox').find('button[data-act]').on('click', function () {
                var act = $(this).data('act');
                var id = $(this).data('id');
                if (act === 'pass') {
                    App.confirm('通过后申请人可在 30 分钟内下载该附件，确定？').then(function (yes) {
                        if (!yes) { return; }
                        App.put('/attachments/applies/' + id + '/approve').then(function () {
                            App.ok('已授权');
                            loadApplies();
                        }).catch(App.err);
                    });
                } else {
                    App.put('/attachments/applies/' + id + '/reject').then(function () {
                        App.ok('已驳回');
                        loadApplies();
                    }).catch(App.err);
                }
            });

            $('#pagerBox').empty().append(App.pager(d, function (p) {
                applyState.page = p;
                loadApplies();
            }));
        }).catch(function (e) {
            $('#contentBox').html('<div class="empty">' + App.escape(e.message) + '</div>');
        });
    }
})();
