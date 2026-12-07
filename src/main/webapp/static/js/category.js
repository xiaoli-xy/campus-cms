/**
 * 栏目管理（乙·M4 栏目分类管理）
 *
 * 展示不限层级的栏目树：支持折叠展开、点栏目名查看该栏目下的文章；
 * 新增 / 编辑都用弹窗，列表上只保留「加子栏目 / 编辑 / 停用 / 删除」。
 *
 * 删除保护、防环检测、停用级联都在服务端，前端只负责把错误提示出来。
 */
(function () {
    'use strict';

    var treeData = [];
    var articleMap = {};      // categoryId -> 该栏目直属的文章列表
    var expanded = {};        // categoryId -> 是否展开（false 表示折叠）
    var dialogMode = null;    // 'create' | 'edit'
    var editingId = null;

    App.init().then(function () {
        App.bindShell();
        var $main = App.main();

        $main.html(
            '<div class="page-head"><div>'
            + '<h2 class="page-title">栏目管理</h2>'
            + '<div class="page-desc">多级栏目树，支持折叠与启停；点击栏目名称可查看该栏目下的文章</div>'
            + '</div>'
            + '<button class="btn btn-primary" id="btnNew">＋ 新建栏目</button>'
            + '</div>'

            + '<div class="card">'
            + '  <h3 class="card-title">栏目树'
            + '    <button class="btn btn-sm" id="btnRefresh">刷新</button></h3>'
            + '  <div id="treeBox"><div class="loading">加载中…</div></div>'
            + '</div>'

            // 新建 / 编辑弹窗
            + '<div class="modal-mask" id="dlgMask"></div>'
            + '<div class="modal" id="dlg">'
            + '  <div class="modal-head"><h3 id="dlgTitle">新建栏目</h3>'
            + '    <button type="button" class="modal-close" id="dlgClose">×</button></div>'
            + '  <div class="modal-body" id="dlgBody"></div>'
            + '  <div class="modal-foot">'
            + '    <button class="btn" id="dlgCancel">取消</button>'
            + '    <button class="btn btn-primary" id="dlgSave">保存</button>'
            + '  </div>'
            + '</div>'
        );

        bindEvents();
        reload();
    }).catch(function () { });

    function bindEvents() {
        $('#btnNew').on('click', function () { openDialog('create', null, null); });
        $('#btnRefresh').on('click', reload);
        $('#dlgClose, #dlgCancel, #dlgMask').on('click', closeDialog);
        $('#dlgSave').on('click', saveDialog);
    }

    // ================================================================
    // 数据加载
    // ================================================================

    function reload() {
        $('#treeBox').html('<div class="loading">加载中…</div>');
        $.when(
            App.get('/categories/tree'),
            App.get('/articles', {page: 1, size: 100})
        ).then(function (tree, page) {
            treeData = tree || [];
            articleMap = {};
            ((page && page.records) || []).forEach(function (a) {
                (articleMap[a.categoryId] = articleMap[a.categoryId] || []).push(a);
            });
            if (!Object.keys(expanded).length) {
                flatten(treeData, 0).forEach(function (item) {
                    expanded[item.node.categoryId] = true;
                });
            }
            renderTree();
        }).catch(function (e) {
            $('#treeBox').html('<div class="empty">' + App.escape((e && e.message) || '加载失败') + '</div>');
        });
    }

    function flatten(nodes, depth, out) {
        out = out || [];
        (nodes || []).forEach(function (n) {
            out.push({node: n, depth: depth});
            if (n.children && n.children.length) {
                flatten(n.children, depth + 1, out);
            }
        });
        return out;
    }

    function findNode(nodes, id) {
        for (var i = 0; i < (nodes || []).length; i++) {
            if (String(nodes[i].categoryId) === String(id)) {
                return nodes[i];
            }
            var child = findNode(nodes[i].children, id);
            if (child) {
                return child;
            }
        }
        return null;
    }

    // ================================================================
    // 渲染
    // ================================================================

    function renderTree() {
        var rows = [];
        collectRows(treeData, 0, rows);

        if (rows.length === 0) {
            $('#treeBox').html('<div class="empty">还没有栏目，点右上角「新建栏目」开始</div>');
            return;
        }

        $('#treeBox').html(
            '<div class="table-wrap"><table class="data-table">'
            + '<thead><tr><th>栏目名称</th><th style="width:90px">文章数</th>'
            + '<th style="width:80px">状态</th><th style="width:240px">简介</th>'
            + '<th style="width:240px">操作</th></tr></thead>'
            + '<tbody>' + rows.join('') + '</tbody></table></div>'
        );

        $('#treeBox').find('button[data-act]').on('click', function () {
            handleAction($(this).data('act'), $(this).data('id'));
        });
        $('#treeBox').find('button[data-toggle]').on('click', function () {
            var id = $(this).data('toggle');
            expanded[id] = expanded[id] === false;
            renderTree();
        });
    }

    function collectRows(nodes, depth, rows) {
        var canEdit = App.hasPerm('category:edit');
        var canAdd = App.hasPerm('category:add');
        var canDel = App.hasPerm('category:delete');

        (nodes || []).forEach(function (c) {
            var kids = c.children || [];
            var arts = articleMap[c.categoryId] || [];
            var hasChild = kids.length > 0 || arts.length > 0;
            var isOpen = expanded[c.categoryId] !== false;

            var actions = '';
            if (canAdd) {
                actions += '<button class="btn btn-sm" data-act="child" data-id="' + c.categoryId + '">加子栏目</button> ';
            }
            if (canEdit) {
                actions += '<button class="btn btn-sm" data-act="edit" data-id="' + c.categoryId + '">编辑</button> ';
                actions += '<button class="btn btn-sm" data-act="toggle" data-id="' + c.categoryId + '">'
                    + (c.status === 1 ? '停用' : '启用') + '</button> ';
            }
            if (canDel) {
                actions += '<button class="btn btn-danger btn-sm" data-act="del" data-id="' + c.categoryId + '">删除</button>';
            }
            if (!actions) {
                actions = '<span class="cell-muted">无权限</span>';
            }

            var toggle = hasChild
                ? '<button class="tree-toggle" data-toggle="' + c.categoryId + '" title="展开 / 折叠">'
                  + (isOpen ? '▾' : '▸') + '</button>'
                : '<span class="tree-toggle tree-toggle-empty"></span>';

            var nameLink = '<a class="cat-link" href="' + App.CTX + '/article?categoryId=' + c.categoryId
                + '&includeChildren=true" title="查看该栏目（含子栏目）下的文章">'
                + App.escape(c.categoryName) + '</a>';

            rows.push(
                '<tr>'
                + '<td><span style="display:inline-block;width:' + (depth * 20) + 'px"></span>'
                + toggle
                + '<span class="cell-title">' + nameLink + '</span></td>'
                + '<td>' + ((c.articleCount || 0) > 0
                    ? '<span class="count-num">' + c.articleCount + '</span>'
                    : '<span class="cell-muted">0</span>') + '</td>'
                + '<td>' + (c.status === 1
                    ? '<span class="badge-status badge-published">启用</span>'
                    : '<span class="badge-status badge-offline">停用</span>') + '</td>'
                + '<td class="cell-muted" style="max-width:240px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap"'
                + ' title="' + App.escape(c.description || '') + '">' + App.escape(c.description || '-') + '</td>'
                + '<td style="white-space:nowrap;min-width:240px">' + actions + '</td>'
                + '</tr>'
            );

            if (isOpen) {
                collectRows(kids, depth + 1, rows);
                // 展开时把该栏目直属的文章也列出来：否则「文章数 2 却看不到文章」很费解
                arts.forEach(function (a) {
                    rows.push(
                        '<tr class="article-leaf">'
                        + '<td><span style="display:inline-block;width:' + ((depth + 1) * 20) + 'px"></span>'
                        + '<span class="tree-toggle tree-toggle-empty"></span>'
                        + '<span class="leaf-dot">·</span>'
                        + '<a class="leaf-link" href="' + App.CTX + '/article/view?id=' + a.articleId + '">'
                        + App.escape(a.title) + '</a></td>'
                        + '<td class="cell-muted">—</td>'
                        + '<td>' + App.statusBadge(a.status) + '</td>'
                        + '<td class="cell-muted">' + App.escape(a.authorName || '-') + '</td>'
                        + '<td class="cell-muted">' + App.fmtTime(a.createTime) + '</td>'
                        + '</tr>'
                    );
                });
            }
        });
    }

    // ================================================================
    // 弹窗
    // ================================================================

    /** 上级栏目下拉：用缩进 + └ 表示层级；编辑时排除自己与自己的子孙 */
    function parentOptions(excludeId) {
        var rows = flatten(treeData, 0);
        var options = '<option value="">（顶级栏目）</option>';
        rows.forEach(function (item) {
            var c = item.node;
            if (excludeId && (String(c.categoryId) === String(excludeId) || isDescendantOf(c, excludeId))) {
                return;
            }
            var prefix = new Array(item.depth + 1).join('　') + (item.depth > 0 ? '└ ' : '');
            options += '<option value="' + c.categoryId + '">' + prefix + App.escape(c.categoryName) + '</option>';
        });
        return options;
    }

    function isDescendantOf(node, ancestorId) {
        var ancestor = findNode(treeData, ancestorId);
        if (!ancestor || !ancestor.catPath || !node.catPath) {
            return false;
        }
        return node.catPath !== ancestor.catPath && node.catPath.indexOf(ancestor.catPath) === 0;
    }

    function openDialog(mode, id, presetParentId) {
        dialogMode = mode;
        editingId = id;

        var node = id ? findNode(treeData, id) : null;
        $('#dlgTitle').text(mode === 'edit' ? '编辑栏目' : '新建栏目');

        $('#dlgBody').html(
            '<div class="form-row">'
            + '  <div class="field full"><label>栏目名称 *</label>'
            + '    <input id="dName" type="text" maxlength="50" placeholder="如：校园新闻"></div>'
            + '</div>'
            + '<div class="form-row">'
            + '  <div class="field full"><label>上级栏目</label>'
            + '    <select id="dParent">' + parentOptions(id) + '</select></div>'
            + '</div>'
            + '<div class="form-row">'
            + '  <div class="field full"><label>栏目简介</label>'
            + '    <input id="dDesc" type="text" maxlength="200" placeholder="可选"></div>'
            + '</div>'
        );

        if (node) {
            $('#dName').val(node.categoryName);
            $('#dParent').val(node.parentId === null ? '' : String(node.parentId));
            $('#dDesc').val(node.description || '');
        } else if (presetParentId != null) {
            $('#dParent').val(String(presetParentId));
        }

        $('#dlg, #dlgMask').addClass('show');
        setTimeout(function () { $('#dName').focus(); }, 50);
    }

    function closeDialog() {
        $('#dlg, #dlgMask').removeClass('show');
        dialogMode = null;
        editingId = null;
    }

    function saveDialog() {
        var name = $.trim($('#dName').val());
        if (!name) {
            App.err({message: '栏目名称不能为空'});
            return;
        }
        var parentVal = $('#dParent').val();
        var payload = {
            categoryName: name,
            parentId: parentVal === '' ? null : Number(parentVal),
            description: $.trim($('#dDesc').val())
        };

        var promise;
        if (dialogMode === 'edit') {
            payload.categoryId = Number(editingId);
            promise = App.put('/categories/' + editingId, payload);
        } else {
            promise = App.post('/categories', payload);
        }

        promise.then(function () {
            App.ok(dialogMode === 'edit' ? '已修改' : '已新增');
            closeDialog();
            reload();
        }).catch(App.err);
    }

    // ================================================================
    // 行内操作
    // ================================================================

    function handleAction(act, id) {
        if (act === 'child') {
            openDialog('create', null, id);
            return;
        }
        if (act === 'edit') {
            openDialog('edit', id, null);
            return;
        }
        if (act === 'toggle') {
            var node = findNode(treeData, id);
            var isOn = node && node.status === 1;
            var childCount = node && node.children ? node.children.length : 0;

            var text = isOn
                ? '停用后该栏目及其所有子栏目都不会出现在「写文章」的栏目下拉里，已有文章不受影响。'
                  + (childCount > 0 ? '（该栏目下有 ' + childCount + ' 个子栏目，将一并停用）' : '')
                  + ' 确定停用？'
                : '启用后该栏目会重新出现在「写文章」的栏目下拉里。确定启用？';

            App.confirm(text, isOn ? '停用栏目' : '启用栏目').then(function (yes) {
                if (!yes) { return; }
                App.put('/categories/' + id + '/status').then(function () {
                    App.ok(isOn ? '已停用（子栏目一并停用）' : '已启用');
                    reload();
                }).catch(App.err);
            });
            return;
        }
        if (act === 'del') {
            App.confirm('删除后不可在列表中看到该栏目，确定删除？').then(function (yes) {
                if (!yes) { return; }
                App.del('/categories/' + id).then(function () {
                    App.ok('已删除');
                    reload();
                }).catch(App.err);
            });
        }
    }
})();
