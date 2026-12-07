/**
 * 栏目管理（乙·M4 栏目分类管理）
 *
 * 展示不限层级的栏目树；支持新增、编辑、启停、删除。
 * 删除保护与防环检测都在服务端，前端只负责把错误提示出来。
 */
(function () {
    'use strict';

    var editingId = null;
    var treeData = [];

    App.init().then(function () {
        App.bindShell();
        var $main = App.main();

        $main.html(
            '<div class="page-head"><div>'
            + '<h2 class="page-title">栏目管理</h2>'
            + '<div class="page-desc">多级栏目树，支持无限层级、排序、启停与删除保护</div>'
            + '</div></div>'

            + '<div class="card" id="formCard">'
            + '  <h3 class="card-title"><span id="formTitle">新增栏目</span>'
            + '    <button class="btn btn-sm" id="btnReset">重置</button></h3>'
            + '  <div class="form-row">'
            + '    <div class="field"><label>栏目名称 *</label>'
            + '      <input id="fName" type="text" maxlength="50" placeholder="如：校园新闻"></div>'
            + '    <div class="field"><label>上级栏目</label>'
            + '      <select id="fParent"><option value="">（顶级栏目）</option></select></div>'
            + '    <div class="field"><label>排序号</label>'
            + '      <input id="fSort" type="number" min="0" placeholder="留空自动排到最后"></div>'
            + '    <div class="field"><label>状态</label>'
            + '      <select id="fStatus"><option value="1">启用</option><option value="0">停用</option></select></div>'
            + '    <div class="field full"><label>栏目简介</label>'
            + '      <input id="fDesc" type="text" maxlength="200" placeholder="可选"></div>'
            + '  </div>'
            + '  <button class="btn btn-primary" id="btnSave">保存栏目</button>'
            + '</div>'

            + '<div class="card">'
            + '  <h3 class="card-title">栏目树'
            + '    <button class="btn btn-sm" id="btnRefresh">刷新</button></h3>'
            + '  <div id="treeBox"><div class="loading">加载中…</div></div>'
            + '</div>'
        );

        bindEvents();
        loadTree();

        // 只读账号（如 chief1 / zhangsan）没有任何 category:* 权限：
        // 隐藏新增表单并给出提示，避免出现"操作列一片空白"让人以为坏了
        var canAny = App.hasPerm('category:add')
            || App.hasPerm('category:edit')
            || App.hasPerm('category:delete');
        if (!canAny) {
            $('#formCard').hide();
            $('#treeBox').closest('.card').before(
                '<div class="card" style="border-left:3px solid #a8442c">'
                + '<div class="cell-muted" style="font-size:13px">'
                + '当前账号（' + App.escape(App.user && App.user.roles ? App.user.roles : '') + '）只有栏目的查看权限，'
                + '新增 / 编辑 / 停用 / 删除按钮不会显示。<br>'
                + '用 <b>admin</b> 或 <b>editor1</b> 登录可以看到完整操作。'
                + '</div></div>'
            );
        }
    }).catch(function () { });

    function bindEvents() {
        $('#btnSave').on('click', save);
        $('#btnReset').on('click', resetForm);
        $('#btnRefresh').on('click', loadTree);
    }

    function loadTree() {
        App.get('/categories/tree').then(function (list) {
            treeData = list || [];
            renderTree();
            renderParentOptions();
        }).catch(function (e) {
            $('#treeBox').html('<div class="empty">' + App.escape(e.message) + '</div>');
        });
    }

    /** 把树拍平成带缩进的行 */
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

    function renderTree() {
        var rows = flatten(treeData, 0);
        if (rows.length === 0) {
            $('#treeBox').html('<div class="empty">还没有栏目，先在上方新增一个</div>');
            return;
        }

        var html = rows.map(function (item) {
            var c = item.node;
            var indent = item.depth * 22;
            var canEdit = App.hasPerm('category:edit');
            var canAdd = App.hasPerm('category:add');
            var canDel = App.hasPerm('category:delete');

            var actions = '';
            if (canEdit) {
                // 上移 / 下移：用户不用理解排序号，点箭头就能调顺序
                actions += '<button class="btn btn-sm" data-act="up" data-id="' + c.categoryId + '" title="上移">↑</button> ';
                actions += '<button class="btn btn-sm" data-act="down" data-id="' + c.categoryId + '" title="下移">↓</button> ';
            }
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
                // 没有权限时不留空白列，明确写出来
                actions = '<span class="cell-muted">无权限</span>';
            }

            return '<tr>'
                + '<td><span style="display:inline-block;width:' + indent + 'px"></span>'
                + (item.depth > 0 ? '<span class="cell-muted">└ </span>' : '')
                + '<span class="cell-title">' + App.escape(c.categoryName) + '</span></td>'
                + '<td><code class="cell-muted">' + App.escape(c.catPath) + '</code></td>'
                + '<td>' + (c.articleCount || 0) + '</td>'
                + '<td>' + c.sortNo + '</td>'
                + '<td>' + (c.status === 1
                    ? '<span class="badge-status badge-published">启用</span>'
                    : '<span class="badge-status badge-offline">停用</span>') + '</td>'
                // 简介可能很长：限制宽度并省略，否则会把右侧「操作」列挤出可视区
                + '<td class="cell-muted" style="max-width:200px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap"'
                + ' title="' + App.escape(c.description || '') + '">'
                + App.escape(c.description || '-') + '</td>'
                + '<td style="white-space:nowrap;min-width:210px">' + actions + '</td>'
                + '</tr>';
        }).join('');

        $('#treeBox').html(
            '<div class="table-wrap"><table class="data-table">'
            + '<thead><tr><th>栏目名称</th><th>物化路径</th><th>文章数</th><th>排序</th><th>状态</th>'
            + '<th style="width:200px">简介</th><th style="width:210px">操作</th></tr></thead>'
            + '<tbody>' + html + '</tbody></table></div>'
        );

        $('#treeBox').find('button[data-act]').on('click', function () {
            var act = $(this).data('act');
            var id = $(this).data('id');
            handleAction(act, id);
        });
    }

    function renderParentOptions() {
        var rows = flatten(treeData, 0);
        var options = '<option value="">（顶级栏目）</option>' + rows.map(function (item) {
            var c = item.node;
            var prefix = new Array(item.depth + 1).join('　') + (item.depth > 0 ? '└ ' : '');
            return '<option value="' + c.categoryId + '">' + prefix + App.escape(c.categoryName) + '</option>';
        }).join('');
        $('#fParent').html(options);
    }

    function handleAction(act, id) {
        if (act === 'up' || act === 'down') {
            App.put('/categories/' + id + '/move?direction=' + act).then(function () {
                loadTree();
            }).catch(App.err);
            return;
        }
        if (act === 'child') {
            resetForm();
            $('#fParent').val(String(id));
            $('#fName').focus();
            return;
        }
        if (act === 'edit') {
            var found = findNode(treeData, id);
            if (!found) { return; }
            editingId = id;
            $('#formTitle').text('编辑栏目：' + found.categoryName);
            $('#fName').val(found.categoryName);
            $('#fParent').val(found.parentId === null ? '' : String(found.parentId));
            $('#fSort').val(found.sortNo);
            $('#fStatus').val(String(found.status));
            $('#fDesc').val(found.description || '');
            window.scrollTo({top: 0, behavior: 'smooth'});
            return;
        }
        if (act === 'toggle') {
            var node = findNode(treeData, id);
            var isCurrentlyOn = node && node.status === 1;

            // 停用是有副作用的操作：栏目会从投稿下拉里消失，先讲清楚再执行
            var confirmText = isCurrentlyOn
                ? '停用后该栏目不会出现在「写文章」的栏目下拉里，已有的文章不受影响。确定停用？'
                : '启用后该栏目会重新出现在「写文章」的栏目下拉里。确定启用？';

            App.confirm(confirmText, isCurrentlyOn ? '停用栏目' : '启用栏目').then(function (yes) {
                if (!yes) { return; }
                App.put('/categories/' + id + '/status').then(function () {
                    App.ok(isCurrentlyOn ? '已停用' : '已启用');
                    loadTree();
                }).catch(App.err);
            });
            return;
        }
        if (act === 'del') {
            App.confirm('删除后不可在列表中看到该栏目，确定删除？').then(function (yes) {
                if (!yes) { return; }
                App.del('/categories/' + id).then(function () {
                    App.ok('已删除');
                    loadTree();
                }).catch(App.err);
            });
        }
    }

    function save() {
        var name = $.trim($('#fName').val());
        if (!name) {
            App.err({message: '栏目名称不能为空'});
            return;
        }
        var parentVal = $('#fParent').val();
        var sortVal = $.trim($('#fSort').val());
        var payload = {
            categoryName: name,
            parentId: parentVal === '' ? null : Number(parentVal),
            // 留空表示"排到最后"，由后端取同级最大排序号 + 10
            sortNo: sortVal === '' ? null : Number(sortVal),
            status: Number($('#fStatus').val()),
            description: $.trim($('#fDesc').val())
        };

        var promise = editingId
            ? App.put('/categories/' + editingId, payload)
            : App.post('/categories', payload);

        promise.then(function () {
            App.ok(editingId ? '已修改' : '已新增');
            resetForm();
            loadTree();
        }).catch(App.err);
    }

    function resetForm() {
        editingId = null;
        $('#formTitle').text('新增栏目');
        $('#fName').val('');
        $('#fParent').val('');
        $('#fSort').val('');
        $('#fStatus').val('1');
        $('#fDesc').val('');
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
})();
