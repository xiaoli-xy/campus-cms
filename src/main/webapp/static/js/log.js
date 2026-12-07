/**
 * 操作日志（公共模块）
 *
 * 日志由 @OperationLog 切面自动写入，这里只做查询与展示。
 */
(function () {
    'use strict';

    var state = {page: 1, size: 15, keyword: '', status: '', username: '', startTime: '', endTime: ''};

    App.init().then(function () {
        App.bindShell();
        var $main = App.main();

        if (!App.hasPerm('log:view')) {
            $main.html('<div class="card"><div class="empty">当前账号没有查看操作日志的权限</div></div>');
            return;
        }

        $main.html(
            '<div class="page-head"><div>'
            + '<h2 class="page-title">操作日志</h2>'
            + '<div class="page-desc">由 AOP 切面自动记录：谁、什么时间、调了什么接口、耗时多久、成功与否</div>'
            + '</div></div>'

            + '<div class="card">'
            + '  <div class="toolbar">'
            + '    <div class="field" style="flex:1 1 220px"><label>关键词</label>'
            + '      <input id="fKeyword" type="text" placeholder="账号 / 操作 / 接口地址"></div>'
            + '    <div class="field"><label>操作人</label>'
            + '      <input id="fUsername" type="text" placeholder="精确匹配" style="width:120px"></div>'
            + '    <div class="field"><label>开始时间</label>'
            + '      <input id="fStart" type="date" style="width:150px"></div>'
            + '    <div class="field"><label>结束时间</label>'
            + '      <input id="fEnd" type="date" style="width:150px"></div>'
            + '    <div class="field"><label>结果</label>'
            + '      <select id="fStatus"><option value="">全部</option>'
            + '        <option value="1">成功</option><option value="0">失败</option></select></div>'
            + '    <button class="btn btn-primary" id="btnSearch">查询</button>'
            + '    <button class="btn" id="btnReset">重置</button>'
            + '  </div>'
            + '  <div id="listBox"><div class="loading">加载中…</div></div>'
            + '  <div id="pagerBox"></div>'
            + '</div>'
        );

        function collect() {
            state.keyword = $.trim($('#fKeyword').val());
            state.username = $.trim($('#fUsername').val());
            state.startTime = $('#fStart').val();
            state.endTime = $('#fEnd').val();
            state.status = $('#fStatus').val();
        }

        $('#btnSearch').on('click', function () {
            state.page = 1;
            collect();
            if (state.startTime && state.endTime && state.startTime > state.endTime) {
                App.err({message: '开始时间不能晚于结束时间'});
                return;
            }
            load();
        });
        $('#fKeyword, #fUsername').on('keydown', function (e) {
            if (e.key === 'Enter') { $('#btnSearch').trigger('click'); }
        });
        $('#btnReset').on('click', function () {
            $('#fKeyword').val('');
            $('#fUsername').val('');
            $('#fStart').val('');
            $('#fEnd').val('');
            $('#fStatus').val('');
            state.page = 1;
            state.keyword = '';
            state.username = '';
            state.startTime = '';
            state.endTime = '';
            state.status = '';
            load();
        });

        load();
    }).catch(function () { });

    function load() {
        var params = {page: state.page, size: state.size};
        if (state.keyword) { params.keyword = state.keyword; }
        if (state.status !== '') { params.status = state.status; }
        if (state.username) { params.username = state.username; }
        if (state.startTime) { params.startTime = state.startTime; }
        if (state.endTime) { params.endTime = state.endTime; }

        App.get('/logs', params).then(function (d) {
            var rows = (d.records || []).map(function (l) {
                var result = l.status === 1
                    ? '<span class="badge-status badge-published">成功</span>'
                    : '<span class="badge-status badge-rejected">失败</span>';
                var cost = l.executeTime === null || l.executeTime === undefined
                    ? '-' : (l.executeTime + ' ms');

                return '<tr>'
                    + '<td class="cell-muted">' + App.fmtTime(l.createTime) + '</td>'
                    + '<td>' + App.escape(l.username || '-') + '</td>'
                    + '<td class="cell-title">' + App.escape(l.operation || '-') + '</td>'
                    + '<td class="cell-muted">' + App.escape(l.method || '-') + '</td>'
                    + '<td class="cell-muted">' + App.escape(l.requestUri || '-') + '</td>'
                    + '<td class="cell-muted">' + App.escape(l.requestIp || '-') + '</td>'
                    + '<td>' + result + '</td>'
                    + '<td class="cell-muted">' + cost + '</td>'
                    + '</tr>';
            }).join('');

            if (!rows) {
                $('#listBox').html('<div class="empty">暂无日志</div>');
                $('#pagerBox').empty();
                return;
            }

            $('#listBox').html(
                '<div class="table-wrap"><table class="data-table">'
                + '<thead><tr><th>时间</th><th>操作人</th><th>操作</th><th>方法</th>'
                + '<th>接口</th><th>IP</th><th>结果</th><th>耗时</th></tr></thead>'
                + '<tbody>' + rows + '</tbody></table></div>'
            );

            $('#pagerBox').empty().append(App.pager(d, function (p) {
                state.page = p;
                load();
            }));
        }).catch(function (e) {
            $('#listBox').html('<div class="empty">' + App.escape(e.message) + '</div>');
        });
    }
})();
