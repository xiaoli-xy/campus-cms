/**
 * 待办审批（乙·M3 审核与发布流转）
 *
 * 任务驱动：审核人从自己的待办里处理，而不是翻文章列表找。
 * 「回避原则」由服务端拦截（提交人不能审批自己的文章），
 * 待办列表本身也已经排除了自己写的文章
 */
(function () {
    'use strict';

    var tab = 'tasks';
    var offlineState = {page: 1, size: 10, status: ''};

    App.init().then(function () {
        App.bindShell();
        var $main = App.main();

        $main.html(
            '<div class="page-head"><div>'
            + '<h2 class="page-title">待办审批</h2>'
            + '<div class="page-desc">两级审批：栏目编辑初审 → 总编终审；提交人不能审批自己的文章</div>'
            + '</div></div>'

            + '<div class="card">'
            + '  <div class="toolbar">'
            + '    <button class="btn btn-primary" data-tab="tasks">我的待办</button>'
            + '    <button class="btn" data-tab="offline">下线申请</button>'
            + '    <span class="spacer"></span>'
            + '    <button class="btn btn-sm" id="btnRefresh">刷新</button>'
            + '  </div>'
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
        render();
    }).catch(function () { });

    function render() {
        $('#pagerBox').empty();
        if (tab === 'tasks') {
            loadTasks();
        } else {
            loadOffline();
        }
    }

    // ================================================================
    // 我的待办
    // ================================================================

    function loadTasks() {
        $('#contentBox').html('<div class="loading">加载中…</div>');
        App.get('/audit/tasks').then(function (list) {
            if (!list || list.length === 0) {
                $('#contentBox').html('<div class="empty">暂无待办，全部处理完了 👍</div>');
                return;
            }

            var rows = list.map(function (t) {
                var node = t.nodeCode === 'CHIEF'
                    ? '<span class="badge-status badge-reviewing">终审</span>'
                    : '<span class="badge-status badge-pending">初审</span>';
                return '<tr>'
                    + '<td class="cell-title">' + App.escape(t.articleTitle) + '</td>'
                    + '<td>' + App.escape(t.authorName || '-') + '</td>'
                    + '<td>' + node + '</td>'
                    + '<td class="cell-muted">' + App.fmtTime(t.createTime) + '</td>'
                    + '<td style="white-space:nowrap">'
                    + '<button class="btn btn-sm" data-act="view" data-id="' + t.articleId + '" data-task="' + t.taskId + '">看内容</button> '
                    + '<button class="btn btn-primary btn-sm" data-act="pass" data-id="' + t.taskId + '">通过</button> '
                    + '<button class="btn btn-danger btn-sm" data-act="reject" data-id="' + t.taskId + '">驳回</button>'
                    + '</td>'
                    + '</tr>';
            }).join('');

            $('#contentBox').html(
                '<div class="table-wrap"><table class="data-table">'
                + '<thead><tr><th>文章标题</th><th>作者</th><th>节点</th><th>进入时间</th><th>操作</th></tr></thead>'
                + '<tbody>' + rows + '</tbody></table></div>'
            );

            $('#contentBox').find('button[data-act]').on('click', function () {
                var act = $(this).data('act');
                var id = $(this).data('id');
                if (act === 'view') { viewArticle(id, $(this).data('task')); }
                if (act === 'pass') { approve(id); }
                if (act === 'reject') { reject(id); }
            });
        }).catch(function (e) {
            $('#contentBox').html('<div class="empty">' + App.escape(e.message) + '</div>');
        });
    }

    /** 正在查看的任务（用于弹窗里直接通过 / 驳回） */
    var viewing = {articleId: null, taskId: null};

    function ensureAuditModal() {
        if ($('#auditModal').length) {
            return;
        }
        $('body').append(
            '<div class="modal-mask" id="auditMask"></div>'
            + '<div class="modal modal-wide" id="auditModal">'
            + '  <div class="modal-head"><h3 id="auditTitle">文章内容</h3>'
            + '    <button type="button" class="modal-close" id="auditClose">×</button></div>'
            + '  <div class="modal-body" id="auditBody"></div>'
            + '  <div class="modal-foot" id="auditFoot"></div>'
            + '</div>'
        );
        $('#auditClose, #auditMask').on('click', function () {
            $('#auditModal, #auditMask').removeClass('show');
        });
    }

    /**
     * 打开文章完整内容：标题、状态、栏目、作者、摘要、正文、标签。
     * 取数走 /articles/{id}/edit（不累加浏览量），底部可直接通过 / 驳回。
     */
    function viewArticle(articleId, taskId) {
        viewing.articleId = articleId;
        viewing.taskId = taskId;

        ensureAuditModal();
        $('#auditTitle').text('文章内容');
        $('#auditBody').html('<div class="loading">加载中…</div>');
        $('#auditFoot').html('<button class="btn" id="auditCancel">关闭</button>');
        $('#auditCancel').on('click', function () {
            $('#auditModal, #auditMask').removeClass('show');
        });
        $('#auditModal, #auditMask').addClass('show');

        $.when(
            App.get('/articles/' + articleId + '/edit'),
            App.get('/tags')
        ).then(function (a, tags) {
            var tagMap = {};
            (tags || []).forEach(function (t) { tagMap[t.tagId] = t.tagName; });
            var chips = (a.tagIds || []).map(function (id) {
                return tagMap[id] ? '<span class="tag-chip">' + App.escape(tagMap[id]) + '</span>' : '';
            }).join('');

            $('#auditTitle').text(a.title);
            $('#auditBody').html(
                '<div class="detail-meta" style="display:flex;gap:10px;align-items:center;flex-wrap:wrap;margin-bottom:6px">'
                + App.statusBadge(a.status)
                + '<span class="cell-muted">' + App.escape(a.categoryName || '未分类') + '</span>'
                + '<span class="cell-muted">· 作者 ' + App.escape(a.authorName || '-') + '</span>'
                + '<span class="cell-muted">· 提交 ' + App.fmtTime(a.createTime) + '</span>'
                + '</div>'
                + (a.summary ? '<div class="detail-summary">' + App.escape(a.summary) + '</div>' : '')
                + '<article class="article-full" style="max-width:none;font-size:14px">'
                + (a.content && $.trim(a.content).length ? a.content : '<p class="cell-muted">（本篇暂无正文）</p>')
                + '</article>'
                + (chips ? '<div class="article-tags">标签：' + chips + '</div>' : '')
            );

            $('#auditFoot').html(
                '<button class="btn" id="auditCancel2">关闭</button>'
                + (taskId
                    ? '<button class="btn btn-danger" id="auditReject">驳回</button>'
                      + '<button class="btn btn-primary" id="auditPass">通过</button>'
                    : '')
            );
            $('#auditCancel2').on('click', function () {
                $('#auditModal, #auditMask').removeClass('show');
            });
            $('#auditPass').on('click', function () {
                $('#auditModal, #auditMask').removeClass('show');
                approve(taskId);
            });
            $('#auditReject').on('click', function () {
                $('#auditModal, #auditMask').removeClass('show');
                reject(taskId);
            });
        }).catch(function (e) {
            $('#auditBody').html('<div class="empty">' + App.escape((e && e.message) || '加载失败') + '</div>');
        });
    }

    function approve(taskId) {
        App.prompt('审批通过', '审核意见（可选）').then(function (opinion) {
            if (opinion === null) { return; }
            App.put('/audit/tasks/' + taskId + '/approve', {opinion: $.trim(opinion)}).then(function () {
                App.ok('已通过');
                loadTasks();
            }).catch(App.err);
        });
    }

    function reject(taskId) {
        App.prompt('驳回', '请填写驳回理由（必填）').then(function (opinion) {
            if (opinion === null) { return; }
            if (!$.trim(opinion)) {
                App.err({message: '驳回必须填写审核意见'});
                return;
            }
            App.put('/audit/tasks/' + taskId + '/reject', {opinion: $.trim(opinion)}).then(function () {
                App.ok('已驳回');
                loadTasks();
            }).catch(App.err);
        });
    }

    // ================================================================
    // 下线申请
    // ================================================================

    function loadOffline() {
        $('#contentBox').html('<div class="loading">加载中…</div>');
        var params = {page: offlineState.page, size: offlineState.size};
        if (offlineState.status !== '') { params.status = offlineState.status; }

        App.get('/audit/offline-applies', params).then(function (d) {
            var rows = (d.records || []).map(function (o) {
                var statusBadge = o.status === 0
                    ? '<span class="badge-status badge-pending">待审批</span>'
                    : (o.status === 1
                        ? '<span class="badge-status badge-published">已通过</span>'
                        : '<span class="badge-status badge-rejected">已驳回</span>');

                var actions = '';
                if (o.status === 0 && App.hasPerm('article:offline')) {
                    actions = '<button class="btn btn-primary btn-sm" data-act="pass" data-id="' + o.applyId + '">通过</button> '
                        + '<button class="btn btn-danger btn-sm" data-act="reject" data-id="' + o.applyId + '">驳回</button>';
                }

                return '<tr>'
                    + '<td class="cell-title">' + App.escape(o.articleTitle || '-') + '</td>'
                    + '<td>' + App.escape(o.applicantName || '-') + '</td>'
                    + '<td>' + App.escape(o.reason) + '</td>'
                    + '<td>' + statusBadge + '</td>'
                    + '<td class="cell-muted">' + App.escape(o.approveOpinion || '-') + '</td>'
                    + '<td class="cell-muted">' + App.fmtTime(o.createTime) + '</td>'
                    + '<td style="white-space:nowrap">' + actions + '</td>'
                    + '</tr>';
            }).join('');

            if (!rows) {
                $('#contentBox').html('<div class="empty">暂无下线申请</div>');
                return;
            }

            $('#contentBox').html(
                '<div class="table-wrap"><table class="data-table">'
                + '<thead><tr><th>文章</th><th>申请人</th><th>理由</th><th>状态</th><th>审批意见</th><th>申请时间</th><th>操作</th></tr></thead>'
                + '<tbody>' + rows + '</tbody></table></div>'
            );

            $('#contentBox').find('button[data-act]').on('click', function () {
                var act = $(this).data('act');
                var id = $(this).data('id');
                if (act === 'pass') { approveOffline(id); }
                if (act === 'reject') { rejectOffline(id); }
            });

            $('#pagerBox').empty().append(App.pager(d, function (p) {
                offlineState.page = p;
                loadOffline();
            }));
        }).catch(function (e) {
            $('#contentBox').html('<div class="empty">' + App.escape(e.message) + '</div>');
        });
    }

    function approveOffline(applyId) {
        App.prompt('通过下线申请', '审批意见（可选）').then(function (opinion) {
            if (opinion === null) { return; }
            App.put('/audit/offline-applies/' + applyId + '/approve', {opinion: $.trim(opinion)})
                .then(function () {
                    App.ok('已通过，文章已下线');
                    loadOffline();
                }).catch(App.err);
        });
    }

    function rejectOffline(applyId) {
        App.prompt('驳回下线申请', '请填写驳回理由（必填）').then(function (opinion) {
            if (opinion === null) { return; }
            if (!$.trim(opinion)) {
                App.err({message: '驳回必须填写审批意见'});
                return;
            }
            App.put('/audit/offline-applies/' + applyId + '/reject', {opinion: $.trim(opinion)})
                .then(function () {
                    App.ok('已驳回');
                    loadOffline();
                }).catch(App.err);
        });
    }
})();
