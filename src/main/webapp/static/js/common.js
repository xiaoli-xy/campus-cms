/**
 * 公共脚本（公共模块）
 *
 * 内容：
 *   1. 上下文路径（由 JSP 注入到 window.__CTX__）
 *   2. 统一请求封装（自动处理 401、统一解析 Result）
 *   3. 页面骨架事件绑定（退出登录、待办红点）
 *   4. 表格 / 分页 / 徽标 / 时间格式化等通用渲染工具
 *
 * 注意：顶部栏与侧边菜单现在由 JSP 在服务端渲染（JSTL 按权限输出），
 * 这里不再动态生成骨架，只负责给已有的 DOM 绑定事件。
 */
(function (window, $) {
    'use strict';

    // 上下文路径：JSP 里用 ${pageContext.request.contextPath} 写入 window.__CTX__
    var CTX = (typeof window.__CTX__ === 'string')
        ? window.__CTX__
        : window.location.pathname.replace(/\/(static|index|category|article|audit|comment|attachment|search|log|login).*$/, '');

    var App = {};

    // ================================================================
    // 1. 请求封装
    // ================================================================

    function api(path) {
        return CTX + '/api' + path;
    }

    /**
     * 统一请求。
     * - 业务错误（code != 200）转成 reject，调用方统一 catch
     * - 401 自动跳登录页
     */
    function request(method, path, data, options) {
        options = options || {};
        var settings = {
            url: api(path),
            type: method,
            dataType: 'json'
        };

        if (data !== undefined && data !== null) {
            if (method === 'GET') {
                settings.data = data;
            } else {
                settings.contentType = 'application/json; charset=UTF-8';
                settings.data = JSON.stringify(data);
            }
        }

        return $.ajax(settings).then(function (res) {
            if (res && res.code === 200) {
                return res.data;
            }
            if (res && res.code === 401) {
                goLogin();
                return $.Deferred().reject({ code: 401, message: '未登录' }).promise();
            }
            return $.Deferred().reject(res || {code: 500, message: '未知错误'}).promise();
        }, function (xhr) {
            if (xhr.status === 401) {
                goLogin();
            }
            var body = xhr.responseJSON || {code: xhr.status, message: '网络异常，请稍后重试'};
            return $.Deferred().reject(body).promise();
        });
    }

    App.get = function (path, data) { return request('GET', path, data); };
    App.post = function (path, data) { return request('POST', path, data); };
    App.put = function (path, data) { return request('PUT', path, data); };
    App.del = function (path, data) { return request('DELETE', path, data); };

    App.CTX = CTX;
    App.api = api;

    function goLogin() {
        window.location.href = CTX + '/login';
    }
    App.goLogin = goLogin;

    // ================================================================
    // 2. 当前用户与权限
    // ================================================================

    App.user = null;

    App.loadUser = function () {
        return App.get('/user/current').then(function (data) {
            App.user = data;
            return data;
        });
    };

    App.hasPerm = function (code) {
        if (!App.user || !App.user.perms) {
            return false;
        }
        return App.user.perms.indexOf(code) >= 0;
    };

    App.hasRole = function (code) {
        if (!App.user || !App.user.roles) {
            return false;
        }
        return App.user.roles.indexOf(code) >= 0;
    };

    // ================================================================
    // 3. 页面骨架（已由 JSP 渲染，这里只绑定事件）
    // ================================================================

    /**
     * 绑定骨架上的交互：退出登录、待办红点。
     * 顶部栏和侧边菜单由 JSP 的 JSTL 输出，JS 不再生成它们。
     */
    App.bindShell = function () {
        $('#btnLogout').on('click', function () {
            App.post('/user/logout').always(function () { goLogin(); });
        });

        // 待办红点：只有能审批的人才查
        if (App.hasPerm('article:audit')) {
            App.get('/audit/tasks/count').then(function (d) {
                if (d && d.count > 0) {
                    $('#taskBadge').text('待办 ' + d.count).show();
                }
            }).catch(function () { /* 忽略 */ });
        }
    };

    /** 取页面内容容器（JSP 里的 <main id="main">） */
    App.main = function () {
        return $('#main');
    };

    // ================================================================
    // 4. 渲染工具
    // ================================================================

    App.escape = function (text) {
        if (text === null || text === undefined) {
            return '';
        }
        return String(text)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    };

    var STATUS_STYLE = {
        0: {text: '草稿',   cls: 'badge-draft'},
        1: {text: '待审核', cls: 'badge-pending'},
        2: {text: '复审中', cls: 'badge-reviewing'},
        3: {text: '已发布', cls: 'badge-published'},
        4: {text: '已驳回', cls: 'badge-rejected'},
        5: {text: '已下线', cls: 'badge-offline'}
    };

    App.statusName = function (status) {
        var s = STATUS_STYLE[status];
        return s ? s.text : '未知';
    };

    App.statusBadge = function (status) {
        var s = STATUS_STYLE[status] || {text: '未知', cls: 'badge-offline'};
        return '<span class="badge-status ' + s.cls + '">' + s.text + '</span>';
    };

    App.secretName = function (level) {
        return {0: '公开', 1: '内部', 2: '机密'}[level] || '未知';
    };

    App.fmtTime = function (value) {
        if (!value) {
            return '-';
        }
        var s = String(value).replace('T', ' ');
        return s.length > 19 ? s.substring(0, 19) : s;
    };

    App.fmtSize = function (bytes) {
        if (!bytes && bytes !== 0) {
            return '-';
        }
        if (bytes < 1024) {
            return bytes + ' B';
        }
        if (bytes < 1024 * 1024) {
            return (bytes / 1024).toFixed(1) + ' KB';
        }
        return (bytes / 1024 / 1024).toFixed(2) + ' MB';
    };

    /**
     * 渲染表格。
     * columns: [{title, width, render(row) -> html}]
     */
    App.table = function (columns, rows, emptyText) {
        if (!rows || rows.length === 0) {
            return '<div class="empty">' + (emptyText || '暂无数据') + '</div>';
        }
        var head = columns.map(function (c) {
            return '<th' + (c.width ? ' style="width:' + c.width + '"' : '') + '>' + c.title + '</th>';
        }).join('');
        var body = rows.map(function (row, index) {
            var tds = columns.map(function (c) {
                return '<td>' + c.render(row, index) + '</td>';
            }).join('');
            return '<tr>' + tds + '</tr>';
        }).join('');
        return '<div class="table-wrap"><table class="data-table">'
            + '<thead><tr>' + head + '</tr></thead><tbody>' + body + '</tbody></table></div>';
    };

    /**
     * 渲染分页条。pageData: {page, size, total, pages}
     */
    App.pager = function (pageData, onGo) {
        var page = pageData.page || 1;
        var pages = pageData.pages || 0;
        var total = pageData.total || 0;

        var buttons = '';
        if (pages > 1) {
            var start = Math.max(1, page - 2);
            var end = Math.min(pages, start + 4);
            start = Math.max(1, end - 4);
            for (var i = start; i <= end; i++) {
                buttons += '<button class="pg-btn' + (i === page ? ' active' : '')
                    + '" data-page="' + i + '">' + i + '</button>';
            }
        }

        var $wrap = $('<div class="pager">'
            + '<span class="pager-info">共 ' + total + ' 条 / ' + pages + ' 页</span>'
            + '<button class="pg-btn" data-page="' + (page - 1) + '"' + (page <= 1 ? ' disabled' : '') + '>上一页</button>'
            + buttons
            + '<button class="pg-btn" data-page="' + (page + 1) + '"' + (page >= pages ? ' disabled' : '') + '>下一页</button>'
            + '</div>');

        $wrap.find('.pg-btn').on('click', function () {
            var target = parseInt($(this).data('page'), 10);
            if (!target || target < 1 || target > pages || target === page) {
                return;
            }
            onGo(target);
        });
        return $wrap;
    };

    App.toast = function (icon, title) {
        return Swal.fire({
            icon: icon,
            title: title,
            showConfirmButton: false,
            timer: 1600
        });
    };

    App.ok = function (title) { return App.toast('success', title || '操作成功'); };
    App.err = function (body) {
        var msg = (body && body.message) ? body.message : '操作失败';
        return Swal.fire({icon: 'error', title: '出错了', text: msg, confirmButtonText: '知道了'});
    };

    App.confirm = function (text, title) {
        return Swal.fire({
            title: title || '确认操作',
            text: text,
            icon: 'warning',
            showCancelButton: true,
            confirmButtonText: '确定',
            cancelButtonText: '取消'
        }).then(function (r) { return r.isConfirmed; });
    };

    /** 输入框弹窗，返回 Promise<string|null> */
    App.prompt = function (title, placeholder) {
        return Swal.fire({
            title: title,
            input: 'textarea',
            inputPlaceholder: placeholder || '',
            showCancelButton: true,
            confirmButtonText: '提交',
            cancelButtonText: '取消'
        }).then(function (r) { return r.isConfirmed ? (r.value || '') : null; });
    };


    /**
     * 级联栏目选择器（Windows 资源管理器风格）。
     *
     * 鼠标移到某一级栏目上，右侧滑出下一级；点击任意一级即选中，
     * 选中后输入框显示完整路径，例如「校园新闻 / 计算机学院」。
     *
     * 面板挂在 body 上并用 fixed 定位：弹窗内部有 transform，
     * 直接放在弹窗里会被裁剪，也会被父元素的 overflow 切掉。
     */
    App.treeSelect = function ($box, cfg) {
        cfg = cfg || {};
        var tree = cfg.tree || [];
        var value = (cfg.selectedId === undefined || cfg.selectedId === null)
            ? '' : String(cfg.selectedId);
        var nameMap = {};
        var pathMap = {};
        var nodeMap = {};

        (function index(nodes, parents) {
            (nodes || []).forEach(function (n) {
                var id = String(n.categoryId);
                nameMap[id] = n.categoryName;
                nodeMap[id] = n;
                pathMap[id] = parents.concat([n.categoryName]);
                index(n.children, pathMap[id]);
            });
        })(tree, []);

        function labelOf(id) {
            return id && pathMap[id] ? pathMap[id].join(' / ') : '';
        }

        function isDisabled(node) {
            var id = String(node.categoryId);
            if (cfg.enabledOnly && node.status !== 1) {
                return true;
            }
            return !!(cfg.disabledIds && cfg.disabledIds.indexOf(id) >= 0);
        }

        // 同一个容器重复初始化时，先把旧面板移除，避免残留
        var prev = $box.data('csPanel');
        if (prev) {
            prev.remove();
        }

        $box.html(
            '<div class="cs">'
            + '  <button type="button" class="cs-trigger">'
            + '    <span class="cs-label">' + App.escape(labelOf(value) || (cfg.placeholder || '请选择')) + '</span>'
            + '    <span class="cs-caret">▾</span>'
            + '  </button>'
            + '</div>'
        );

        var $label = $box.find('.cs-label');
        var $panel = $('<div class="cs-panel" hidden></div>').appendTo(document.body);
        $box.data('csPanel', $panel);

        function position() {
            var trigger = $box.find('.cs-trigger')[0];
            if (!trigger) { return; }
            var r = trigger.getBoundingClientRect();
            $panel.css({position: 'fixed', left: r.left + 'px', top: (r.bottom + 4) + 'px'});

            // 右边放不下就往左挪
            var w = $panel.outerWidth();
            if (r.left + w > window.innerWidth - 12) {
                $panel.css('left', Math.max(8, window.innerWidth - w - 12) + 'px');
            }
            // 下面放不下就翻到上方
            var h = $panel.outerHeight();
            if (r.bottom + 4 + h > window.innerHeight - 12) {
                $panel.css('top', Math.max(8, r.top - h - 4) + 'px');
            }
        }

        function renderColumn(level, nodes) {
            $panel.find('.cs-col').each(function () {
                if (Number($(this).data('level')) >= level) {
                    $(this).remove();
                }
            });

            var html = '<ul class="cs-col" data-level="' + level + '">';
            if (level === 0 && cfg.allowEmpty) {
                html += '<li class="cs-item cs-empty' + (value === '' ? ' selected' : '') + '" data-id="">'
                    + App.escape(cfg.emptyLabel || '（顶级栏目）') + '</li>';
            }
            (nodes || []).forEach(function (n) {
                var id = String(n.categoryId);
                var kids = n.children || [];
                html += '<li class="cs-item'
                    + (id === value ? ' selected' : '')
                    + (isDisabled(n) ? ' disabled' : '')
                    + '" data-id="' + id + '" data-has-kids="' + (kids.length ? 1 : 0) + '">'
                    + '<span class="cs-name">' + App.escape(n.categoryName) + '</span>'
                    + (kids.length ? '<span class="cs-arrow">›</span>' : '')
                    + '</li>';
            });
            html += '</ul>';
            $panel.append(html);

            var $col = $panel.find('.cs-col[data-level="' + level + '"]');

            $col.find('.cs-item').on('mouseenter', function () {
                var id = String($(this).data('id') || '');
                $col.find('.cs-item').removeClass('active');
                $(this).addClass('active');

                if ($(this).attr('data-has-kids') !== '1') {
                    $panel.find('.cs-col').each(function () {
                        if (Number($(this).data('level')) > level) {
                            $(this).remove();
                        }
                    });
                    return;
                }
                var node = nodeMap[id];
                if (node) {
                    renderColumn(level + 1, node.children || []);
                }
            });

            $col.find('.cs-item').on('click', function (e) {
                e.stopPropagation();
                if ($(this).hasClass('disabled')) {
                    return;
                }
                var id = String($(this).data('id') || '');
                value = id;
                $label.text(id ? labelOf(id) : (cfg.emptyLabel || '请选择'));
                $box.data('tsValue', id === '' ? null : Number(id));
                close();
                if (typeof cfg.onChange === 'function') {
                    cfg.onChange(id ? Number(id) : null);
                }
            });
        }

        function open() {
            renderColumn(0, tree);
            $panel.prop('hidden', false);
            // 打开时展开已选项所在层级
            if (value && pathMap[value]) {
                var chain = pathMap[value];
                var nodes = tree;
                for (var i = 0; i < chain.length - 1 && nodes; i++) {
                    var found = null;
                    for (var j = 0; j < nodes.length; j++) {
                        if (nodes[j].categoryName === chain[i]) {
                            found = nodes[j];
                            break;
                        }
                    }
                    if (!found) { break; }
                    renderColumn(i + 1, found.children || []);
                    nodes = found.children;
                }
                $panel.find('.cs-item[data-id="' + value + '"]').addClass('active');
            }
            position();
        }

        function close() {
            $panel.prop('hidden', true);
        }

        $box.find('.cs-trigger').on('click', function (e) {
            e.stopPropagation();
            if ($panel.prop('hidden')) {
                open();
            } else {
                close();
            }
        });

        // 面板自身的点击不要冒泡到 document，否则点一下就关
        $panel.on('click', function (e) {
            e.stopPropagation();
        });

        // 点击外部 / Esc / 页面滚动，都收起
        var ns = '.cs-' + ($box.attr('id') || Math.random().toString(36).slice(2));
        $(document).on('click' + ns, close);
        $(document).on('keydown' + ns, function (e) {
            if (e.key === 'Escape') { close(); }
        });
        $(window).on('scroll' + ns + ' resize' + ns, close);

        return {
            get: function () {
                return (value === '' || value === null || value === undefined) ? null : Number(value);
            },
            set: function (id) {
                value = (id === null || id === undefined || id === '') ? '' : String(id);
                $box.data('tsValue', value === '' ? null : Number(value));
                $label.text(value ? labelOf(value) : (cfg.emptyLabel || '请选择'));
                $panel.find('.cs-item').removeClass('selected');
                if (value !== '') {
                    $panel.find('.cs-item[data-id="' + value + '"]').addClass('selected');
                }
            }
        };
    };

    App.init = function () {
        return App.loadUser();
    };

    window.App = App;
})(window, jQuery);
