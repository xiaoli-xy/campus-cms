/**
 * 用户管理（公共模块）
 *
 * 三件事：
 *   1. 分页查用户（GET /api/users/page），支持按账号 / 姓名模糊搜索
 *   2. 展示角色：后端已把 role_code 拼成 "ADMIN、EDITOR" 放进 roles 字段
 *   3. 分配角色（PUT /api/users/{userId}/roles/{roleId}）
 *      单角色模型：分配新角色会替换旧角色，避免权限膨胀
 *
 * 权限：页面要求 user:manage，分配角色另需 user:assign。
 * 真正的拦截在 PermissionAspect，这里只做入口控制与提示。
 */
(function () {
    'use strict';

    // 角色编码 → 中文名
    var ROLE_TEXT = {
        ADMIN: '超级管理员',
        EDITOR: '栏目编辑',
        CHIEF: '总编',
        USER: '普通用户'
    };

    var state = {page: 1, size: 10, keyword: ''};
    var allRoles = [];

    App.init().then(function () {
        App.bindShell();
        var $main = App.main();

        if (!App.hasPerm('user:manage')) {
            $main.html('<div class="card"><div class="empty">当前账号没有用户管理权限</div></div>');
            return;
        }

        $main.html(
            '<div class="page-head"><div>'
            + '<h2 class="page-title">用户管理</h2>'
            + '<div class="page-desc">查看后台账号并分配角色；角色决定该账号能调用哪些接口（RBAC 四表模型）</div>'
            + '</div></div>'

            + '<div class="card">'
            + '  <div class="toolbar">'
            + '    <div class="field" style="flex:1 1 260px"><label>关键词</label>'
            + '      <input id="fKeyword" type="text" placeholder="账号或姓名"></div>'
            + '    <button class="btn btn-primary" id="btnSearch">查询</button>'
            + '    <button class="btn" id="btnReset">重置</button>'
            + '  </div>'
            + '  <div id="listBox"><div class="loading">加载中…</div></div>'
            + '  <div id="pagerBox"></div>'
            + '</div>'
        );

        $('#btnSearch').on('click', function () {
            state.page = 1;
            state.keyword = $.trim($('#fKeyword').val());
            load();
        });
        $('#btnReset').on('click', function () {
            $('#fKeyword').val('');
            state.page = 1;
            state.keyword = '';
            load();
        });
        $('#fKeyword').on('keydown', function (e) {
            if (e.key === 'Enter') { $('#btnSearch').trigger('click'); }
        });

        // 角色字典先取好，分配时直接用
        App.get('/users/roles').then(function (list) {
            allRoles = list || [];
            load();
        }).catch(function (e) {
            $('#listBox').html('<div class="empty">' + App.escape(e.message || '角色加载失败') + '</div>');
        });
    }).catch(function () { /* 401 已在 common.js 里跳转 */ });

    function load() {
        var params = {page: state.page, size: state.size};
        if (state.keyword) { params.keyword = state.keyword; }

        App.get('/users/page', params).then(function (d) {
            var rows = (d.records || []).map(function (u) {
                var roleText = (u.roles || '')
                    .split('、')
                    .filter(function (x) { return x; })
                    .map(function (c) { return ROLE_TEXT[c] || c; })
                    .join('、');

                var roleCell = roleText
                    ? App.escape(roleText)
                    : '<span class="cell-muted">未分配</span>';

                var statusCell = u.status === 1
                    ? '<span class="badge-status badge-published">正常</span>'
                    : '<span class="badge-status badge-offline">停用</span>';

                var opCell = App.hasPerm('user:assign')
                    ? '<button class="btn btn-sm btn-primary" data-uid="' + u.userId
                      + '" data-name="' + App.escape(u.username) + '">分配角色</button>'
                    : '<span class="cell-muted">-</span>';

                return '<tr>'
                    + '<td class="cell-muted">' + u.userId + '</td>'
                    + '<td class="cell-title">' + App.escape(u.username) + '</td>'
                    + '<td>' + App.escape(u.realName || '-') + '</td>'
                    + '<td class="cell-muted">' + App.escape(u.email || '-') + '</td>'
                    + '<td>' + roleCell + '</td>'
                    + '<td>' + statusCell + '</td>'
                    + '<td class="cell-muted">' + App.fmtTime(u.createTime) + '</td>'
                    + '<td>' + opCell + '</td>'
                    + '</tr>';
            }).join('');

            if (!rows) {
                $('#listBox').html('<div class="empty">没有匹配的用户</div>');
                $('#pagerBox').empty();
                return;
            }

            $('#listBox').html(
                '<div class="table-wrap"><table class="data-table">'
                + '<thead><tr><th style="width:60px">ID</th><th>账号</th><th>姓名</th>'
                + '<th>邮箱</th><th>角色</th><th style="width:80px">状态</th>'
                + '<th style="width:150px">创建时间</th><th style="width:110px">操作</th></tr></thead>'
                + '<tbody>' + rows + '</tbody></table></div>'
            );

            $('#listBox').find('button[data-uid]').on('click', function () {
                openAssign($(this).data('uid'), $(this).data('name'));
            });

            $('#pagerBox').empty().append(App.pager(d, function (p) {
                state.page = p;
                load();
            }));
        }).catch(function (e) {
            $('#listBox').html('<div class="empty">' + App.escape(e.message || '加载失败') + '</div>');
        });
    }

    function openAssign(userId, username) {
        var options = allRoles.map(function (r) {
            return '<option value="' + r.roleId + '">'
                + App.escape(r.roleName) + '（' + App.escape(r.roleCode) + '）</option>';
        }).join('');

        Swal.fire({
            title: '分配角色',
            html: '<div style="text-align:left;font-size:13px">'
                + '<div style="margin-bottom:10px;color:#666">用户：<b>' + App.escape(username) + '</b></div>'
                + '<select id="swalRole" class="swal2-select" style="width:100%;display:block;margin:0">'
                + options + '</select>'
                + '<div style="margin-top:10px;color:#999;font-size:12px">'
                + '单角色模型：分配后原角色会被替换</div>'
                + '</div>',
            showCancelButton: true,
            confirmButtonText: '确定',
            cancelButtonText: '取消',
            focusConfirm: false,
            preConfirm: function () {
                var v = $('#swalRole').val();
                if (!v) {
                    Swal.showValidationMessage('请选择角色');
                    return false;
                }
                return v;
            }
        }).then(function (res) {
            if (!res.isConfirmed) { return; }
            App.put('/users/' + userId + '/roles/' + res.value).then(function () {
                App.ok('角色已更新');
                load();
            }).catch(function (e) {
                App.err(e);
            });
        });
    }
})();
