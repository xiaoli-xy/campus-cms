/**
 * 评论与举报（甲·M2 评论互动管理）
 *
 * 三个页签：评论列表 / 举报单 / 敏感词库
 * 举报处置同样是「单据化 + 回避原则」的流程：举报人不能处置自己的举报，
 * 被举报评论的作者也不能处置针对自己的举报
 */
(function () {
    'use strict';

    var tab = 'comments';
    var commentState = {page: 1, size: 10, status: '', keyword: ''};
    var reportState = {page: 1, size: 10, status: ''};

    App.init().then(function () {
        App.bindShell();
        var $main = App.main();

        $main.html(
            '<div class="page-head"><div>'
            + '<h2 class="page-title">评论与举报</h2>'
            + '<div class="page-desc">敏感词分两级：替换级替换为 ***，拦截级直接拒绝提交</div>'
            + '</div></div>'

            + '<div class="card">'
            + '  <div class="toolbar">'
            + '    <button class="btn btn-primary" data-tab="comments">评论列表</button>'
            + '    <button class="btn" data-tab="reports">举报单</button>'
            + '    <button class="btn" data-tab="words">敏感词库</button>'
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
        render();
    }).catch(function () { });

    function render() {
        $('#pagerBox').empty();
        $('#filterBox').empty();
        if (tab === 'comments') { renderCommentFilter(); loadComments(); }
        else if (tab === 'reports') { renderReportFilter(); loadReports(); }
        else { loadWords(); }
    }

    // ================================================================
    // 评论
    // ================================================================

    function renderCommentFilter() {
        $('#filterBox').html(
            '<div class="toolbar">'
            + '  <div class="field"><label>关键词</label>'
            + '    <input id="cfKeyword" type="text" placeholder="评论内容或文章标题"></div>'
            + '  <div class="field"><label>状态</label>'
            + '    <select id="cfStatus"><option value="">全部</option>'
            + '      <option value="1">正常</option><option value="2">已屏蔽</option><option value="0">待审</option>'
            + '    </select></div>'
            + '  <button class="btn btn-primary" id="btnCmtSearch">查询</button>'
            + '</div>'
        );
        $('#btnCmtSearch').on('click', function () {
            commentState.page = 1;
            commentState.keyword = $.trim($('#cfKeyword').val());
            commentState.status = $('#cfStatus').val();
            loadComments();
        });
    }

    function loadComments() {
        if (!App.hasPerm('comment:manage')) {
            $('#contentBox').html('<div class="empty">当前账号没有评论管理权限</div>');
            return;
        }
        var params = {page: commentState.page, size: commentState.size};
        if (commentState.keyword) { params.keyword = commentState.keyword; }
        if (commentState.status !== '') { params.status = commentState.status; }

        App.get('/comments/admin', params).then(function (d) {
            var rows = (d.records || []).map(function (c) {
                var badge = c.status === 2
                    ? '<span class="badge-status badge-offline">已屏蔽</span>'
                    : '<span class="badge-status badge-published">正常</span>';
                var actions = c.status !== 2
                    ? '<button class="btn btn-sm" data-act="shield" data-id="' + c.commentId + '">屏蔽</button>'
                    : '';
                return '<tr>'
                    + '<td style="max-width:320px">' + App.escape(c.content) + '</td>'
                    + '<td class="cell-muted">' + App.escape(c.articleTitle || '-') + '</td>'
                    + '<td>' + App.escape(c.username || '-') + '</td>'
                    + '<td>' + badge + '</td>'
                    + '<td class="cell-muted">' + App.fmtTime(c.createTime) + '</td>'
                    + '<td>' + actions + '</td>'
                    + '</tr>';
            }).join('');

            if (!rows) {
                $('#contentBox').html('<div class="empty">暂无评论</div>');
                return;
            }
            $('#contentBox').html(
                '<div class="table-wrap"><table class="data-table">'
                + '<thead><tr><th>内容</th><th>文章</th><th>评论人</th><th>状态</th><th>时间</th><th>操作</th></tr></thead>'
                + '<tbody>' + rows + '</tbody></table></div>'
            );
            $('#contentBox').find('button[data-act="shield"]').on('click', function () {
                var id = $(this).data('id');
                App.confirm('屏蔽后该评论不再展示，数据仍保留，确定？').then(function (yes) {
                    if (!yes) { return; }
                    App.put('/comments/' + id + '/shield').then(function () {
                        App.ok('已屏蔽');
                        loadComments();
                    }).catch(App.err);
                });
            });
            $('#pagerBox').empty().append(App.pager(d, function (p) {
                commentState.page = p;
                loadComments();
            }));
        }).catch(function (e) {
            $('#contentBox').html('<div class="empty">' + App.escape(e.message) + '</div>');
        });
    }

    // ================================================================
    // 举报单
    // ================================================================

    function renderReportFilter() {
        $('#filterBox').html(
            '<div class="toolbar">'
            + '  <div class="field"><label>状态</label>'
            + '    <select id="rfStatus"><option value="">全部</option>'
            + '      <option value="0">待处理</option><option value="1">已处理</option><option value="2">已驳回</option>'
            + '    </select></div>'
            + '  <button class="btn btn-primary" id="btnRepSearch">查询</button>'
            + '</div>'
        );
        $('#btnRepSearch').on('click', function () {
            reportState.page = 1;
            reportState.status = $('#rfStatus').val();
            loadReports();
        });
    }

    function loadReports() {
        if (!App.hasPerm('report:handle')) {
            $('#contentBox').html('<div class="empty">当前账号没有举报处置权限</div>');
            return;
        }
        var params = {page: reportState.page, size: reportState.size};
        if (reportState.status !== '') { params.status = reportState.status; }

        App.get('/reports', params).then(function (d) {
            var rows = (d.records || []).map(function (r) {
                var badge = r.status === 0
                    ? '<span class="badge-status badge-pending">待处理</span>'
                    : (r.status === 1
                        ? '<span class="badge-status badge-published">已处理</span>'
                        : '<span class="badge-status badge-rejected">已驳回</span>');
                var resultText = {1: '忽略', 2: '屏蔽评论', 3: '删除评论'}[r.handleResult] || '-';
                var actions = '';
                if (r.status === 0) {
                    actions = '<button class="btn btn-sm" data-act="ignore" data-id="' + r.reportId + '">忽略</button> '
                        + '<button class="btn btn-sm" data-act="shield" data-id="' + r.reportId + '">屏蔽评论</button> '
                        + '<button class="btn btn-danger btn-sm" data-act="delete" data-id="' + r.reportId + '">删除评论</button>';
                }
                return '<tr>'
                    + '<td style="max-width:240px">' + App.escape(r.commentContent || '（评论已删除）') + '</td>'
                    + '<td>' + App.escape(r.reason) + '</td>'
                    + '<td>' + App.escape(r.reporterName || '-') + '</td>'
                    + '<td>' + badge + '</td>'
                    + '<td class="cell-muted">' + resultText + '</td>'
                    + '<td class="cell-muted">' + App.fmtTime(r.createTime) + '</td>'
                    + '<td style="white-space:nowrap">' + actions + '</td>'
                    + '</tr>';
            }).join('');

            if (!rows) {
                $('#contentBox').html('<div class="empty">暂无举报单</div>');
                return;
            }
            $('#contentBox').html(
                '<div class="table-wrap"><table class="data-table">'
                + '<thead><tr><th>被举报评论</th><th>举报理由</th><th>举报人</th><th>状态</th><th>处置</th><th>时间</th><th>操作</th></tr></thead>'
                + '<tbody>' + rows + '</tbody></table></div>'
            );
            $('#contentBox').find('button[data-act]').on('click', function () {
                handleReport($(this).data('id'), $(this).data('act'));
            });
            $('#pagerBox').empty().append(App.pager(d, function (p) {
                reportState.page = p;
                loadReports();
            }));
        }).catch(function (e) {
            $('#contentBox').html('<div class="empty">' + App.escape(e.message) + '</div>');
        });
    }

    function handleReport(reportId, act) {
        var resultMap = {ignore: 1, shield: 2, delete: 3};
        var labelMap = {ignore: '忽略举报', shield: '屏蔽该评论', delete: '删除该评论'};
        App.prompt(labelMap[act], '处理说明（可选）').then(function (remark) {
            if (remark === null) { return; }
            App.put('/reports/' + reportId + '/handle', {
                handleResult: resultMap[act],
                remark: $.trim(remark)
            }).then(function () {
                App.ok('已处置');
                loadReports();
            }).catch(App.err);
        });
    }

    // ================================================================
    // 敏感词库
    // ================================================================

    function loadWords() {
        App.get('/sensitive-words').then(function (list) {
            var toolbar = App.hasPerm('comment:manage')
                ? '<div class="toolbar">'
                + '  <div class="field"><label>新增敏感词</label>'
                + '    <input id="wWord" type="text" maxlength="50" placeholder="如：代考"></div>'
                + '  <div class="field"><label>级别</label>'
                + '    <select id="wLevel"><option value="1">替换级（替换为 ***）</option>'
                + '      <option value="2">拦截级（直接拒绝提交）</option></select></div>'
                + '  <button class="btn btn-primary" id="btnAddWord">添加</button>'
                + '</div>'
                : '';
            $('#filterBox').html(toolbar);

            var rows = (list || []).map(function (w) {
                var level = w.level === 2
                    ? '<span class="badge-status badge-rejected">拦截级</span>'
                    : '<span class="badge-status badge-pending">替换级</span>';
                var del = App.hasPerm('comment:manage')
                    ? '<button class="btn btn-danger btn-sm" data-act="del" data-id="' + w.wordId + '">删除</button>'
                    : '';
                return '<tr><td class="cell-title">' + App.escape(w.word) + '</td>'
                    + '<td>' + level + '</td>'
                    + '<td class="cell-muted">' + App.fmtTime(w.createTime) + '</td>'
                    + '<td>' + del + '</td></tr>';
            }).join('');

            $('#contentBox').html(rows
                ? '<div class="table-wrap"><table class="data-table">'
                + '<thead><tr><th>敏感词</th><th>级别</th><th>创建时间</th><th>操作</th></tr></thead>'
                + '<tbody>' + rows + '</tbody></table></div>'
                : '<div class="empty">词库为空，添加后立即生效（无需重启）</div>');

            $('#btnAddWord').on('click', addWord);
            $('#contentBox').find('button[data-act="del"]').on('click', function () {
                var id = $(this).data('id');
                App.confirm('删除后该词不再拦截，确定？').then(function (yes) {
                    if (!yes) { return; }
                    App.del('/sensitive-words/' + id).then(function () {
                        App.ok('已删除');
                        loadWords();
                    }).catch(App.err);
                });
            });
        }).catch(function (e) {
            $('#contentBox').html('<div class="empty">' + App.escape(e.message) + '</div>');
        });
    }

    function addWord() {
        var word = $.trim($('#wWord').val());
        if (!word) {
            App.err({message: '敏感词不能为空'});
            return;
        }
        App.post('/sensitive-words', {word: word, level: Number($('#wLevel').val())})
            .then(function () {
                App.ok('已添加，词库已重建');
                loadWords();
            }).catch(App.err);
    }
})();
