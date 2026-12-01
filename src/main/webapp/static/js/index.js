/**
 * 后台首页（公共模块）
 *
 * 页面骨架、统计数字、最新文章、我的待办都由 index.jsp 在服务端用 JSTL 渲染，
 * 这里只负责两块需要实时计算的区块：栏目分布、附件下载排行。
 * 两者都通过 RESTful 接口取数（ApiFox 可直接联调）。
 */
(function () {
    'use strict';

    App.init().then(function () {
        App.bindShell();
        loadDistribution();
        loadTopDownloads();
    }).catch(function () { /* 401 已在 common.js 里跳转 */ });

    function loadDistribution() {
        App.get('/stats/category-distribution').then(function (list) {
            var withData = (list || []).filter(function (i) { return i.count > 0; });
            if (withData.length === 0) {
                $('#dist').html('<div class="empty">暂无数据</div>');
                return;
            }
            var max = Math.max.apply(null, withData.map(function (i) { return i.count; }));
            var rows = withData.map(function (i) {
                var pct = max === 0 ? 0 : Math.round(i.count / max * 100);
                return '<div style="margin-bottom:9px">'
                    + '<div style="display:flex;justify-content:space-between;font-size:12px;margin-bottom:3px">'
                    + '<span>' + App.escape(i.categoryName) + '</span><span class="cell-muted">' + i.count + '</span></div>'
                    + '<div style="height:7px;background:#eee9dd;overflow:hidden">'
                    + '<div style="height:100%;width:' + pct + '%;background:#2c5545"></div>'
                    + '</div></div>';
            }).join('');
            $('#dist').html(rows);
        }).catch(function (e) {
            $('#dist').html('<div class="empty">' + App.escape(e.message || '加载失败') + '</div>');
        });
    }

    function loadTopDownloads() {
        App.get('/attachments/top', {limit: 5}).then(function (list) {
            if (!list || list.length === 0) {
                $('#top').html('<div class="empty">暂无下载记录</div>');
                return;
            }
            var rows = list.map(function (a, i) {
                return '<div style="display:flex;justify-content:space-between;gap:10px;padding:7px 0;border-bottom:1px solid #ebe6db">'
                    + '<span class="cell-title" style="flex:1;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">'
                    + (i + 1) + '. ' + App.escape(a.originName) + '</span>'
                    + '<span class="cell-muted">' + a.downloadCount + ' 次</span>'
                    + '</div>';
            }).join('');
            $('#top').html(rows);
        }).catch(function (e) {
            $('#top').html('<div class="empty">' + App.escape(e.message || '加载失败') + '</div>');
        });
    }
})();
