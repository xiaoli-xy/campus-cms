/**
 * 文章管理（甲·M1 文章内容管理）
 *
 * 多条件分页 + 多维排序 + 批量操作 + 详情（状态轨迹 / 审批记录 / 版本历史）
 */
(function () {
    'use strict';

    var state = {page: 1, size: 10, keyword: '', categoryId: '', status: '', sortField: '', asc: false};
    var selected = {};
    var catFilter = null;
    var offlinePending = {};   // articleId -> 已有待审批的下线申请

    // 从栏目管理页跳过来时会带上 categoryId 与 includeChildren，进来就按栏目筛好
    var urlParams = new URLSearchParams(window.location.search);
    var initCategoryId = urlParams.get('categoryId');
    var initIncludeChildren = urlParams.get('includeChildren') === 'true';

    App.init().then(function () {
        App.bindShell();
        var $main = App.main();

        $main.html(
            '<div class="page-head">'
            + '  <div><h2 class="page-title">文章管理</h2>'
            + '    <div class="page-desc">发布必须经两级审批；批量操作为提交审核 / 紧急下架 / 删除</div></div>'
            + '  <div style="display:flex;gap:8px">'
            + '    <button class="btn" id="btnBackCategory">← 返回栏目管理</button>'
            + '    <button class="btn btn-primary" id="btnNew">＋ 写文章</button>'
            + '  </div>'
            + '</div>'

            + '<div class="card">'
            + '  <div class="toolbar">'
            + '    <div class="field"><label>关键词</label>'
            + '      <input id="fKeyword" type="text" placeholder="标题或摘要"></div>'
            + '    <div class="field" style="flex:0 0 230px"><label>栏目</label><div id="catFilter"></div></div>'
            + '    <div class="field"><label>范围</label>'
            + '      <label class="check-inline"><input type="checkbox" id="fIncludeChildren"> 含子栏目</label></div>'
            + '    <div class="field"><label>状态</label>'
            + '      <select id="fStatus"><option value="">全部</option>'
            + '        <option value="0">草稿</option><option value="1">待审核</option>'
            + '        <option value="2">复审中</option><option value="3">已发布</option>'
            + '        <option value="4">已驳回</option><option value="5">已下线</option>'
            + '      </select></div>'
            + '    <div class="field"><label>排序</label>'
            + '      <select id="fSort"><option value="">默认（置顶+时间）</option>'
            + '        <option value="viewCount">浏览量</option>'
            + '        <option value="publishTime">发布时间</option>'
            + '        <option value="title">标题</option>'
            + '      </select></div>'
            + '    <div class="field"><label>方向</label>'
            + '      <select id="fAsc"><option value="false">降序</option><option value="true">升序</option></select></div>'
            + '    <button class="btn btn-primary" id="btnSearch">查询</button>'
            + '    <button class="btn" id="btnReset">重置</button>'
            + '  </div>'

            + '  <div class="toolbar">'
            + '    <span class="cell-muted" id="selInfo">已选 0 条</span>'
            + '    <span class="spacer"></span>'
            + '    <button class="btn" id="btnBatchSubmit">批量提交审核</button>'
            + '    <button class="btn" id="btnBatchOffline">批量下架</button>'
            + '    <button class="btn btn-danger" id="btnBatchDelete">批量删除</button>'
            + '  </div>'

            + '  <div id="listBox"><div class="loading">加载中…</div></div>'
            + '  <div id="pagerBox"></div>'
            + '</div>'

            // 详情抽屉：转成 JSP 后页面上没有这段骨架了，必须由脚本自己创建，
            // 否则 openDetail() 里的 $('#drawer').addClass('show') 作用在空集合上，
            // 表现就是“点详情没反应”。
            + '<div class="drawer-mask" id="drawerMask"></div>'
            + '<aside class="drawer" id="drawer">'
            + '  <div class="drawer-head">'
            + '    <h3 id="drawerTitle">文章详情</h3>'
            + '    <button type="button" class="drawer-close" id="drawerClose">×</button>'
            + '  </div>'
            + '  <div class="drawer-body" id="drawerBody"></div>'
            + '</aside>'
        );

        bindEvents();
        // 列表放在栏目下拉加载完成后拉取，避免带着空筛选先查一次
        loadCategories();
    }).catch(function () { });

    function bindEvents() {
        $('#btnSearch').on('click', function () { state.page = 1; collectFilters(); loadList(); });
        $('#btnReset').on('click', function () {
            $('#fKeyword').val(''); $('#fStatus').val('');
            if (catFilter) { catFilter.set(''); }
            $('#fSort').val(''); $('#fAsc').val('false'); $('#fIncludeChildren').prop('checked', false);
            state.page = 1; collectFilters(); loadList();
        });
        $('#fKeyword').on('keydown', function (e) {
            if (e.key === 'Enter') { state.page = 1; collectFilters(); loadList(); }
        });
        $('#btnNew').on('click', function () { window.location.href = App.CTX + '/article/edit'; });
        $('#btnBackCategory').on('click', function () { window.location.href = App.CTX + '/category'; });

        $('#btnBatchSubmit').on('click', function () { batch('batch-submit', '提交审核'); });
        $('#btnBatchOffline').on('click', function () { batch('batch-offline', '下架'); });
        $('#btnBatchDelete').on('click', function () { batch('batch-delete', '删除', true); });

        $('#drawerClose, #drawerMask').on('click', closeDrawer);
    }

    function collectFilters() {
        state.keyword = $.trim($('#fKeyword').val());
        state.categoryId = catFilter ? catFilter.get() : null;
        state.status = $('#fStatus').val();
        state.sortField = $('#fSort').val();
        state.asc = $('#fAsc').val() === 'true';
        state.includeChildren = $('#fIncludeChildren').prop('checked');
    }

    function loadCategories() {
        App.get('/categories/tree').then(function (tree) {
            catFilter = App.treeSelect($('#catFilter'), {
                tree: tree || [],
                selectedId: initCategoryId,
                allowEmpty: true,
                emptyLabel: '全部栏目',
                placeholder: '全部栏目'
            });
            catFilter.set(initCategoryId || '');
            if (initCategoryId) {
                $('#fIncludeChildren').prop('checked', initIncludeChildren);
                state.categoryId = String(initCategoryId);
                state.includeChildren = initIncludeChildren;
            }
            loadList();
        }).catch(function (e) {
            $('#listBox').html('<div class="empty">' + App.escape(e.message || '栏目加载失败') + '</div>');
        });
    }

    function loadList() {
        var params = {page: state.page, size: state.size};
        if (state.keyword) { params.keyword = state.keyword; }
        if (state.categoryId) { params.categoryId = state.categoryId; }
        if (state.includeChildren) { params.includeChildren = true; }
        if (state.status !== '') { params.status = state.status; }
        if (state.sortField) { params.sortField = state.sortField; params.asc = state.asc; }

        $('#listBox').html('<div class="loading">加载中…</div>');

        // 顺手把「待审批的下线申请」也取回来，用于把按钮显示成「已申请下线」
        var pendingReq = App.hasPerm('article:offline')
            ? App.get('/audit/offline-applies', {page: 1, size: 100, status: 0})
            : $.Deferred().resolve({records: []}).promise();

        $.when(App.get('/articles', params), pendingReq).then(function (d, pending) {
            offlinePending = {};
            ((pending && pending.records) || []).forEach(function (o) {
                offlinePending[o.articleId] = true;
            });
            selected = {};
            renderList(d);
            renderPager(d);
        }).catch(function (e) {
            $('#listBox').html('<div class="empty">' + App.escape(e.message) + '</div>');
        });
    }

    function renderList(d) {
        var rows = (d.records || []).map(function (a) {
            var tags = a.tagNames
                ? a.tagNames.split(',').map(function (t) {
                    return '<span class="tag-chip">' + App.escape(t) + '</span>';
                }).join('')
                : '<span class="cell-muted">-</span>';

            var actions = '<button class="btn btn-sm" data-act="detail" data-id="' + a.articleId + '">详情</button> ';
            // 草稿或已驳回的文章，直接给一个「提交审核」入口，不必先去勾选再点批量按钮
            if (App.hasPerm('article:submit') && (a.status === 0 || a.status === 4)) {
                actions += '<button class="btn btn-primary btn-sm" data-act="submit" data-id="'
                    + a.articleId + '">提交审核</button> ';
            }
            if (App.hasPerm('article:edit')) {
                actions += '<button class="btn btn-sm" data-act="edit" data-id="' + a.articleId + '">编辑</button> ';
            }
            if (App.hasPerm('article:offline') && a.status === 3) {
                if (offlinePending[a.articleId]) {
                    // 已经提交过申请：按钮置灰，避免看起来"点了没反应"
                    actions += '<button class="btn btn-sm" disabled title="已提交下线申请，等待审批">'
                        + '已申请下线</button> ';
                } else {
                    actions += '<button class="btn btn-sm" data-act="offline" data-id="' + a.articleId + '">申请下线</button> ';
                }
            }
            if (App.hasPerm('article:delete')) {
                actions += '<button class="btn btn-danger btn-sm" data-act="del" data-id="' + a.articleId + '">删除</button>';
            }

            return '<tr>'
                + '<td><input type="checkbox" class="row-check" data-id="' + a.articleId + '"></td>'
                // 标题可能很长：限制宽度并省略，否则会把右侧「操作」列挤出可视区
                + '<td style="max-width:340px;overflow:hidden">'
                + '<div class="cell-title" style="overflow:hidden;text-overflow:ellipsis;white-space:nowrap"'
                + ' title="' + App.escape(a.title) + '">' + App.escape(a.title)
                + (a.isTop === 1 ? ' <span class="badge-status badge-rejected">置顶</span>' : '') + '</div>'
                + '<div class="cell-muted">' + tags + '</div></td>'
                + '<td>' + App.escape(a.categoryName || '-') + '</td>'
                + '<td>' + App.escape(a.authorName || '-') + '</td>'
                + '<td>' + App.statusBadge(a.status) + '</td>'
                + '<td>' + (a.viewCount || 0) + '</td>'
                + '<td class="cell-muted">' + App.fmtTime(a.createTime) + '</td>'
                + '<td style="white-space:nowrap;min-width:200px">' + actions + '</td>'
                + '</tr>';
        }).join('');

        if (!rows) {
            $('#listBox').html('<div class="empty">没有符合条件的文章</div>');
            return;
        }

        $('#listBox').html(
            '<div class="table-wrap"><table class="data-table">'
            + '<thead><tr>'
            + '<th style="width:36px"><input type="checkbox" id="checkAll"></th>'
            + '<th style="width:340px">标题</th><th>栏目</th><th>作者</th><th>状态</th><th>浏览</th>'
            + '<th>创建时间</th><th style="width:200px">操作</th>'
            + '</tr></thead><tbody>' + rows + '</tbody></table></div>'
        );

        $('#checkAll').on('change', function () {
            var checked = $(this).prop('checked');
            $('.row-check').prop('checked', checked).each(function () {
                var id = $(this).data('id');
                if (checked) { selected[id] = true; } else { delete selected[id]; }
            });
            updateSelInfo();
        });

        $('.row-check').on('change', function () {
            var id = $(this).data('id');
            if ($(this).prop('checked')) { selected[id] = true; } else { delete selected[id]; }
            updateSelInfo();
        });

        $('#listBox').find('button[data-act]').on('click', function () {
            var act = $(this).data('act');
            var id = $(this).data('id');
            if (act === 'detail') { openDetail(id); }
            if (act === 'edit') { window.location.href = App.CTX + '/article/edit?id=' + id; }
            if (act === 'offline') { applyOffline(id); }
            if (act === 'del') { removeOne(id); }
            if (act === 'submit') { submitOne(id); }
        });
    }

    /** 单篇提交审核：复用批量接口，传一个只含该文章的数组 */
    function submitOne(id) {
        App.confirm('提交后文章进入「待审核」，等待栏目编辑初审。确定提交？', '提交审核').then(function (yes) {
            if (!yes) { return; }
            App.put('/articles/batch-submit', [id]).then(function () {
                App.ok('已提交审核');
                loadList();
            }).catch(App.err);
        });
    }

    function renderPager(d) {
        $('#pagerBox').empty().append(App.pager(d, function (p) {
            state.page = p;
            loadList();
        }));
    }

    function updateSelInfo() {
        $('#selInfo').text('已选 ' + Object.keys(selected).length + ' 条');
    }

    function ids() {
        return Object.keys(selected).map(Number);
    }

    function batch(path, label, isDelete) {
        var list = ids();
        if (list.length === 0) {
            App.err({message: '请先勾选要' + label + '的文章'});
            return;
        }
        App.confirm('确定对选中的 ' + list.length + ' 篇文章执行「' + label + '」？').then(function (yes) {
            if (!yes) { return; }
            var promise = isDelete ? App.del('/articles/' + path, list) : App.put('/articles/' + path, list);
            promise.then(function () {
                App.ok('已' + label);
                loadList();
            }).catch(App.err);
        });
    }

    function removeOne(id) {
        App.confirm('删除后文章进入逻辑删除状态，确定删除？').then(function (yes) {
            if (!yes) { return; }
            App.del('/articles/' + id).then(function () {
                App.ok('已删除');
                loadList();
            }).catch(App.err);
        });
    }

    function applyOffline(id) {
        App.prompt('申请下线', '请填写下线理由（审批人通过后文章才会下线）').then(function (reason) {
            if (reason === null) { return; }
            if (!$.trim(reason)) {
                App.err({message: '请填写下线理由'});
                return;
            }
            App.post('/articles/' + id + '/offline-apply', {reason: reason}).then(function () {
                offlinePending[id] = true;
                App.ok('申请已提交，等待审批');
                loadList();
            }).catch(App.err);
        });
    }

    // ================================================================
    // 详情抽屉
    // ================================================================

    function openDetail(id) {
        $('#drawerTitle').text('文章详情');
        $('#drawerBody').html('<div class="loading">加载中…</div>');
        $('#drawer, #drawerMask').addClass('show');

        App.get('/articles/' + id).then(function (a) {
            $('#drawerTitle').text(a.title);
            $('#drawerBody').html(
                '<div class="detail-meta" style="display:flex;gap:10px;align-items:center;flex-wrap:wrap;margin-bottom:6px">'
                + App.statusBadge(a.status)
                + '<span class="cell-muted">' + App.escape(a.categoryName || '未分类') + '</span>'
                + '<span class="cell-muted">· ' + App.escape(a.authorName || '-') + '</span>'
                + '<span class="cell-muted">· 浏览 ' + (a.viewCount || 0) + '</span>'
                + '</div>'
                + '<div class="cell-muted" style="margin-bottom:2px">创建 '
                + App.fmtTime(a.createTime)
                + (a.publishTime ? '　发布 ' + App.fmtTime(a.publishTime) : '　尚未发布')
                + '</div>'
                + (a.summary ? '<div class="detail-summary">' + App.escape(a.summary) + '</div>' : '')
                + '<div class="article-read">'
                + (a.content && $.trim(a.content).length ? a.content : '<p class="cell-muted">（本篇暂无正文）</p>')
                + '</div>'
                + '<div style="margin:12px 0 4px">'
                + '<button class="btn btn-sm" id="btnReadFull">阅读全文 ↗</button>'
                + '<span class="cell-muted" style="margin-left:8px;font-size:12px">以网页形式打开整篇内容</span>'
                + '</div>'
                + '<h4 style="font-size:14px;margin:22px 0 12px">状态轨迹</h4>'
                + '<ul class="timeline" id="flowList"><li class="cell-muted">加载中…</li></ul>'
                + '<h4 style="font-size:14px;margin:22px 0 12px">审批记录</h4>'
                + '<div id="recordList" class="cell-muted">加载中…</div>'
                + '<h4 style="font-size:14px;margin:22px 0 12px">版本历史</h4>'
                + '<div id="versionList" class="cell-muted">加载中…</div>'
            );

            $('#btnReadFull').on('click', function () {
                window.location.href = App.CTX + '/article/view?id=' + id;
            });

            loadFlows(id);
            loadRecords(id);
            loadVersions(id);
        }).catch(function (e) {
            $('#drawerBody').html('<div class="empty">' + App.escape(e.message) + '</div>');
        });
    }

    function closeDrawer() {
        $('#drawer, #drawerMask').removeClass('show');
    }

    function loadFlows(id) {
        App.get('/articles/' + id + '/flows').then(function (list) {
            if (!list || list.length === 0) {
                $('#flowList').html('<li class="cell-muted">暂无轨迹</li>');
                return;
            }
            $('#flowList').html(list.map(function (f) {
                return '<li><div class="tl-title">' + App.statusName(f.toStatus)
                    + (f.fromStatus !== null && f.fromStatus !== undefined
                        ? '（来自 ' + App.statusName(f.fromStatus) + '）' : '') + '</div>'
                    + '<div class="tl-meta">' + App.escape(f.operatorName || '-') + ' · '
                    + App.fmtTime(f.createTime) + (f.remark ? ' · ' + App.escape(f.remark) : '') + '</div></li>';
            }).join(''));
        });
    }

    function loadRecords(id) {
        App.get('/audit/records/' + id).then(function (list) {
            if (!list || list.length === 0) {
                $('#recordList').html('暂无审批记录');
                return;
            }
            $('#recordList').html('<div class="table-wrap"><table class="data-table"><thead><tr>'
                + '<th>审核人</th><th>结论</th><th>意见</th><th>耗时</th><th>时间</th></tr></thead><tbody>'
                + list.map(function (r) {
                    var sec = Math.round((r.costTime || 0) / 1000);
                    return '<tr><td>' + App.escape(r.auditorName || '-') + '</td>'
                        + '<td>' + (r.result === 1
                            ? '<span class="badge-status badge-published">通过</span>'
                            : '<span class="badge-status badge-rejected">驳回</span>') + '</td>'
                        + '<td>' + App.escape(r.opinion || '-') + '</td>'
                        + '<td class="cell-muted">' + sec + ' 秒</td>'
                        + '<td class="cell-muted">' + App.fmtTime(r.createTime) + '</td></tr>';
                }).join('') + '</tbody></table></div>');
        });
    }

    function loadVersions(id) {
        App.get('/articles/' + id + '/versions').then(function (list) {
            if (!list || list.length === 0) {
                $('#versionList').html('暂无历史版本');
                return;
            }
            $('#versionList').html(list.map(function (v) {
                var canRollback = App.hasPerm('article:edit');
                return '<div style="display:flex;justify-content:space-between;align-items:center;gap:8px;padding:6px 0;border-bottom:1px solid #ebe6db">'
                    + '<span>v' + v.versionNo + '　' + App.escape(v.title || '') + '</span>'
                    + '<span class="cell-muted">' + App.escape(v.editorName || '-') + ' · ' + App.fmtTime(v.createTime)
                    + (canRollback ? '　<button class="btn btn-sm" data-rb="' + v.versionNo + '">回滚</button>' : '')
                    + '</span></div>';
            }).join(''));

            $('#versionList').find('button[data-rb]').on('click', function () {
                var vno = $(this).data('rb');
                App.confirm('确定回滚到 v' + vno + '？回滚会生成一个新版本，历史不会丢失。').then(function (yes) {
                    if (!yes) { return; }
                    App.put('/articles/' + id + '/rollback/' + vno).then(function () {
                        App.ok('已回滚');
                        openDetail(id);
                        loadList();
                    }).catch(App.err);
                });
            });
        });
    }
})();
