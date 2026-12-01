/**
 * 附件管理（丙 · M5）
 *
 * 功能：上传四道校验提示、MD5 秒传、密级展示、机密附件下载授权申请、
 *       授权审批、按天去重下载日志（后端记录）、下载越权拦截。
 */
(function () {
    'use strict';

    var state = { page: 1, size: 10, keyword: '', secretLevel: '', tab: 'attach' };

    App.init().then(function () {
        App.bindShell();
        bindEvents();
        loadAttach();
    }).catch(function () { });

    function bindEvents() {
        $('#btnSearch').on('click', function () {
            state.page = 1;
            state.keyword = $.trim($('#kw').val());
            state.secretLevel = $('#secretFilter').val();
            loadAttach();
        });

        // 列表 / 申请单 切换
        $('.filter-tabs .pg-btn').on('click', function () {
            $('.filter-tabs .pg-btn').removeClass('active');
            $(this).addClass('active');
            var apply = $(this).data('apply');
            if (apply === 1) {
                state.tab = 'apply';
                $('#attachList').hide();
                $('#applyList').show();
                loadApply();
            } else {
                state.tab = 'attach';
                $('#applyList').hide();
                $('#attachList').show();
                loadAttach();
            }
        });

        // 上传
        $('#fileInput').on('change', function () {
            var file = this.files[0];
            if (!file) { return; }
            var allowed = ['pdf', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx',
                'jpg', 'jpeg', 'png', 'gif', 'zip', 'txt', 'csv'];
            var ext = (file.name.split('.').pop() || '').toLowerCase();
            if (allowed.indexOf(ext) < 0) {
                App.err({ message: '不允许上传 .' + ext + ' 类型的文件' });
                this.value = '';
                return;
            }
            if (file.size > 10 * 1024 * 1024) {
                App.err({ message: '文件大小超过 10MB 上限' });
                this.value = '';
                return;
            }
            var form = new FormData();
            form.append('file', file);
            // 密级默认公开；内部 / 机密由编辑在后台调整
            form.append('secretLevel', '0');

            $.ajax({
                url: App.api('/attachments/upload'),
                type: 'POST',
                data: form,
                processData: false,
                contentType: false,
                dataType: 'json'
            }).then(function (res) {
                if (res && res.code === 200) {
                    App.ok('上传成功' + (res.data && res.data.md5 ? '（已入库）' : ''));
                    $('#fileInput').val('');
                    loadAttach();
                } else {
                    App.err(res || { message: '上传失败' });
                }
            }).catch(function (xhr) {
                var body = xhr.responseJSON || { message: '网络异常' };
                App.err(body);
                $('#fileInput').val('');
            });
        });
    }

    function loadAttach() {
        var params = { page: state.page, size: state.size };
        if (state.keyword) { params.keyword = state.keyword; }
        if (state.secretLevel !== '') { params.secretLevel = state.secretLevel; }

        App.get('/attachments/page', params).then(function (d) {
            var rows = (d.records || []).map(function (a) {
                var secretBadge = '<span class="badge-status ' + secretCls(a.secretLevel) + '">'
                    + App.secretName(a.secretLevel) + '</span>';
                var ops = '';

                // 下载：机密级先申请；公开 / 内部直接下载
                if (a.secretLevel === 2) {
                    ops += '<button class="btn btn-sm btn-outline" data-apply="' + a.attachmentId + '">申请授权</button> ';
                } else {
                    ops += '<button class="btn btn-sm btn-primary" data-download="' + a.attachmentId + '">下载</button> ';
                }
                if (App.hasPerm('attachment:approve')) {
                    ops += '<button class="btn btn-sm" data-freeze="' + a.attachmentId + '" data-status="' + (a.status === 1 ? 0 : 1) + '">'
                        + (a.status === 1 ? '冻结' : '解冻') + '</button> ';
                    ops += '<button class="btn btn-sm btn-danger" data-del="' + a.attachmentId + '">删除</button>';
                }

                return '<tr>'
                    + '<td class="cell-title" style="max-width:260px">' + App.escape(a.originName) + '</td>'
                    + '<td class="cell-muted">' + App.escape(a.ext || '-') + '</td>'
                    + '<td class="cell-muted">' + App.fmtSize(a.fileSize) + '</td>'
                    + '<td>' + secretBadge + '</td>'
                    + '<td class="cell-muted">' + App.escape(a.uploaderName || '-') + '</td>'
                    + '<td class="cell-muted">' + (a.downloadCount || 0) + ' 次</td>'
                    + '<td class="cell-muted">' + App.fmtTime(a.createTime) + '</td>'
                    + '<td>' + ops + '</td>'
                    + '</tr>';
            }).join('');

            if (!rows) {
                $('#attachList').html('<div class="empty">暂无附件</div>');
                return;
            }

            $('#attachList').html(
                '<div class="table-wrap"><table class="data-table">'
                + '<thead><tr><th>文件名</th><th>类型</th><th>大小</th><th>密级</th>'
                + '<th>上传人</th><th>下载次数</th><th>上传时间</th><th>操作</th></tr></thead>'
                + '<tbody>' + rows + '</tbody></table></div>'
            );

            bindRowEvents();
            $('#attachList').append(App.pager(d, function (p) { state.page = p; loadAttach(); }));
        }).catch(function (e) {
            $('#attachList').html('<div class="empty">' + App.escape(e.message) + '</div>');
        });
    }

    function secretCls(level) {
        return level === 2 ? 'badge-rejected' : level === 1 ? 'badge-pending' : 'badge-published';
    }

    function bindRowEvents() {
        // 直接下载（公开 / 内部）
        $('[data-download]').off('click').on('click', function () {
            var id = $(this).data('download');
            window.location.href = App.api('/attachments/' + id + '/download');
        });

        // 机密附件申请授权
        $('[data-apply]').off('click').on('click', function () {
            var id = $(this).data('apply');
            App.prompt('申请下载授权', '请说明使用理由（至少 5 个字符）').then(function (reason) {
                if (reason === null) { return; }
                App.post('/attachments/' + id + '/apply', { reason: reason }).then(function () {
                    App.ok('申请已提交，等待审批');
                }).catch(App.err);
            });
        });

        // 冻结 / 解冻
        $('[data-freeze]').off('click').on('click', function () {
            var id = $(this).data('freeze');
            var status = $(this).data('status');
            App.confirm('确定' + (status === 1 ? '解冻' : '冻结') + '该附件？').then(function (ok) {
                if (!ok) { return; }
                App.put('/attachments/' + id + '/freeze', { status: status }).then(function () {
                    App.ok('操作成功');
                    loadAttach();
                }).catch(App.err);
            });
        });

        // 删除
        $('[data-del]').off('click').on('click', function () {
            var id = $(this).data('del');
            App.confirm('删除后不可恢复，确定删除该附件？').then(function (ok) {
                if (!ok) { return; }
                App.del('/attachments/' + id).then(function () {
                    App.ok('已删除');
                    loadAttach();
                }).catch(App.err);
            });
        });
    }

    function loadApply() {
        App.get('/attachments/applies', { page: 1, size: 20 }).then(function (d) {
            var rows = (d.records || []).map(function (r) {
                var statusText = { 0: '待审批', 1: '已通过', 2: '已驳回', 3: '已过期' }[r.status] || '未知';
                var ops = '';
                if (r.status === 0 && App.hasPerm('attachment:approve')) {
                    ops += '<button class="btn btn-sm btn-primary" data-pass="' + r.applyId + '">通过</button> ';
                    ops += '<button class="btn btn-sm btn-danger" data-reject="' + r.applyId + '">驳回</button>';
                }
                return '<tr>'
                    + '<td class="cell-title">' + App.escape(r.attachmentName || '-') + '</td>'
                    + '<td class="cell-muted">' + App.escape(r.applicantName || '-') + '</td>'
                    + '<td style="max-width:220px">' + App.escape(r.reason || '-') + '</td>'
                    + '<td>' + statusText + '</td>'
                    + '<td class="cell-muted">' + App.fmtTime(r.createTime) + '</td>'
                    + '<td>' + ops + '</td>'
                    + '</tr>';
            }).join('');

            $('#applyList').html(
                '<div class="table-wrap"><table class="data-table">'
                + '<thead><tr><th>附件</th><th>申请人</th><th>理由</th><th>状态</th>'
                + '<th>申请时间</th><th>操作</th></tr></thead><tbody>'
                + (rows || '<tr><td colspan="6"><div class="empty">暂无申请单</div></td></tr>')
                + '</tbody></table></div>'
            );

            $('[data-pass]').off('click').on('click', function () {
                var id = $(this).data('pass');
                App.put('/attachments/applies/' + id + '/approve?pass=true').then(function () {
                    App.ok('已通过，授权 30 分钟内有效');
                    loadApply();
                }).catch(App.err);
            });
            $('[data-reject]').off('click').on('click', function () {
                var id = $(this).data('reject');
                App.prompt('驳回意见', '可填写驳回理由').then(function (opinion) {
                    if (opinion === null) { return; }
                    App.put('/attachments/applies/' + id + '/approve?pass=false', { opinion: opinion })
                        .then(function () { App.ok('已驳回'); loadApply(); }).catch(App.err);
                });
            });
        }).catch(function (e) {
            $('#applyList').html('<div class="empty">' + App.escape(e.message) + '</div>');
        });
    }
})();
