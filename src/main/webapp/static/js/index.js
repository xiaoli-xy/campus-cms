/**
 * 后台首页（公共模块）
 *
 * 页面骨架、统计数字、最新文章、我的待办都由 index.jsp 在服务端用 JSTL 渲染，
 * 这里负责需要实时计算的区块：状态分布环形图、近 7 天发布趋势、栏目分布、附件下载排行。
 * 图表用内联 SVG 画，不引入任何图表库（离线可用、不增加依赖）。
 */
(function () {
    'use strict';

    // 状态 → 名称与配色（与列表页的状态徽标保持一致）
    var STATUS = [
        {key: 'articleDraft',     name: '草稿',   color: '#b9b2a3'},
        {key: 'articlePending',   name: '待审核', color: '#d9a13b'},
        {key: 'articleReviewing', name: '复审中', color: '#7f9f8a'},
        {key: 'articlePublished', name: '已发布', color: '#2c5545'},
        {key: 'articleRejected',  name: '已驳回', color: '#a8442c'},
        {key: 'articleOffline',   name: '已下线', color: '#8c857a'}
    ];

    App.init().then(function () {
        App.bindShell();
        loadStatusChart();
        loadTrendChart();
        loadDistribution();
        loadTopDownloads();
    }).catch(function () { /* 401 已在 common.js 里跳转 */ });

    // ------------------------------------------------------------------
    // 1. 文章状态分布（环形图）
    // ------------------------------------------------------------------
    function loadStatusChart() {
        App.get('/stats/overview').then(function (o) {
            var items = STATUS.map(function (s) {
                return {name: s.name, color: s.color, value: Number(o[s.key] || 0)};
            }).filter(function (i) { return i.value > 0; });

            var total = items.reduce(function (sum, i) { return sum + i.value; }, 0);
            if (total === 0) {
                $('#chartStatus').html('<div class="empty">暂无文章数据</div>');
                return;
            }

            var r = 54;
            var c = 2 * Math.PI * r;
            var offset = 0;
            var arcs = items.map(function (i) {
                var len = i.value / total * c;
                var seg = '<circle class="donut-seg" cx="80" cy="80" r="' + r + '" fill="none"'
                    + ' stroke="' + i.color + '" stroke-width="17"'
                    + ' stroke-dasharray="' + len.toFixed(2) + ' ' + (c - len).toFixed(2) + '"'
                    + ' stroke-dashoffset="' + (-offset).toFixed(2) + '"'
                    + ' transform="rotate(-90 80 80)"></circle>';
                offset += len;
                return seg;
            }).join('');

            var svg = '<svg viewBox="0 0 160 160" class="donut">'
                + '<circle cx="80" cy="80" r="' + r + '" fill="none" stroke="#eee9dd" stroke-width="17"></circle>'
                + arcs
                + '<text x="80" y="76" text-anchor="middle" class="donut-num">' + total + '</text>'
                + '<text x="80" y="95" text-anchor="middle" class="donut-cap">篇文章</text>'
                + '</svg>';

            var legend = items.map(function (i) {
                var pct = Math.round(i.value / total * 100);
                return '<div class="legend-item">'
                    + '<span class="legend-dot" style="background:' + i.color + '"></span>'
                    + '<span class="legend-name">' + i.name + '</span>'
                    + '<span class="legend-val">' + i.value + '</span>'
                    + '<span class="legend-pct">' + pct + '%</span>'
                    + '</div>';
            }).join('');

            $('#chartStatus').html('<div class="donut-wrap">' + svg + '<div class="legend">' + legend + '</div></div>');
        }).catch(function (e) {
            $('#chartStatus').html('<div class="empty">' + App.escape(e.message || '加载失败') + '</div>');
        });
    }

    // ------------------------------------------------------------------
    // 2. 近 7 天发布趋势（柱状图）
    // ------------------------------------------------------------------
    function loadTrendChart() {
        App.get('/stats/publish-trend', {days: 7}).then(function (list) {
            list = list || [];
            if (list.length === 0) {
                $('#chartTrend').html('<div class="empty">暂无发布记录</div>');
                return;
            }

            var W = 360, H = 170;
            var padL = 26, padR = 10, padT = 16, padB = 28;
            var innerW = W - padL - padR;
            var innerH = H - padT - padB;

            var max = Math.max.apply(null, list.map(function (i) { return i.count; }));
            if (max === 0) { max = 1; }
            var top = Math.max(2, Math.ceil(max / 2) * 2);

            var step = innerW / list.length;
            var barW = Math.min(26, step * 0.52);

            var grid = '';
            [0, 0.5, 1].forEach(function (f) {
                var y = padT + innerH * (1 - f);
                grid += '<line class="grid-line" x1="' + padL + '" y1="' + y + '" x2="' + (W - padR) + '" y2="' + y + '"></line>'
                    + '<text class="axis-text" x="' + (padL - 6) + '" y="' + (y + 3.5) + '" text-anchor="end">'
                    + Math.round(top * f) + '</text>';
            });

            var bars = list.map(function (i, idx) {
                var h = i.count === 0 ? 0 : Math.max(2, innerH * (i.count / top));
                var x = padL + step * idx + (step - barW) / 2;
                var y = padT + innerH - h;
                return '<rect class="bar" x="' + x.toFixed(1) + '" y="' + y.toFixed(1) + '"'
                    + ' width="' + barW.toFixed(1) + '" height="' + h.toFixed(1) + '" rx="1.5"></rect>'
                    + (i.count > 0
                        ? '<text class="bar-val" x="' + (x + barW / 2).toFixed(1) + '" y="' + (y - 5).toFixed(1)
                          + '" text-anchor="middle">' + i.count + '</text>'
                        : '')
                    + '<text class="axis-text" x="' + (padL + step * idx + step / 2).toFixed(1) + '"'
                    + ' y="' + (H - padB + 16) + '" text-anchor="middle">' + App.escape(i.day) + '</text>';
            }).join('');

            var total = list.reduce(function (s, i) { return s + i.count; }, 0);

            $('#chartTrend').html(
                '<svg viewBox="0 0 ' + W + ' ' + H + '" class="barchart">'
                + grid
                + '<line class="axis-line" x1="' + padL + '" y1="' + (padT + innerH)
                + '" x2="' + (W - padR) + '" y2="' + (padT + innerH) + '"></line>'
                + bars
                + '</svg>'
                + '<div class="chart-foot">近 7 天共发布 <b>' + total + '</b> 篇</div>'
            );
        }).catch(function (e) {
            $('#chartTrend').html('<div class="empty">' + App.escape(e.message || '加载失败') + '</div>');
        });
    }

    // ------------------------------------------------------------------
    // 3. 栏目分布（横向条形）
    // ------------------------------------------------------------------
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

    // ------------------------------------------------------------------
    // 4. 附件下载排行
    // ------------------------------------------------------------------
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
