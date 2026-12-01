/**
 * 标签与内容检索（丙 · M6）
 *
 * 功能：标签云按引用次数加权、关键词全文检索、按标签聚合检索、文章标签展示。
 */
(function () {
    'use strict';

    var state = { page: 1, size: 10, keyword: '', tagId: '' };

    App.init().then(function () {
        App.bindShell();
        loadCloud();
        loadTags();
        loadSearch();

        $('#btnSearch').on('click', function () {
            state.page = 1;
            state.keyword = $.trim($('#kw').val());
            state.tagId = $('#tagFilter').val();
            loadSearch();
        });
        $('#kw').on('keydown', function (e) {
            if (e.key === 'Enter') { $('#btnSearch').trigger('click'); }
        });
        $('#tagFilter').on('change', function () {
            state.page = 1;
            state.tagId = $(this).val();
            loadSearch();
        });
    }).catch(function () { });

    function loadCloud() {
        App.get('/tags/cloud').then(function (cloud) {
            if (!cloud || !cloud.length) {
                $('#tagCloud').html('<div class="empty">暂无标签</div>');
                return;
            }
            var max = Math.max.apply(null, cloud.map(function (t) { return t.useCount || 0; }));
            var min = Math.min.apply(null, cloud.map(function (t) { return t.useCount || 0; }));
            $('#tagCloud').html(cloud.map(function (t) {
                var size = 14;
                if (max > min) {
                    var ratio = (t.useCount - min) / (max - min);
                    size = 14 + Math.round(ratio * 12);
                }
                var active = String(state.tagId) === String(t.tagId);
                return '<span class="tag-cloud-item' + (active ? ' active' : '') + '" data-tag="' + t.tagId + '"'
                    + ' style="font-size:' + size + 'px;color:' + (t.tagColor || '#0d6efd') + '">'
                    + App.escape(t.tagName) + '<span class="tag-count">(' + (t.useCount || 0) + ')</span></span>';
            }).join(''));

            $('#tagCloud .tag-cloud-item').on('click', function () {
                var id = $(this).data('tag');
                $('#tagFilter').val(id);
                state.tagId = id;
                state.page = 1;
                loadSearch();
            });
        }).catch(function () { });
    }

    function loadTags() {
        App.get('/tags').then(function (tags) {
            var opts = '<option value="">全部标签</option>' + tags.map(function (t) {
                return '<option value="' + t.tagId + '">' + App.escape(t.tagName) + '</option>';
            }).join('');
            $('#tagFilter').html(opts);
        }).catch(function () { });
    }

    function loadSearch() {
        var params = { page: state.page, size: state.size };
        if (state.keyword) { params.keyword = state.keyword; }
        if (state.tagId) { params.tagId = state.tagId; }

        App.get('/tags/search', params).then(function (d) {
            var rows = (d.records || []).map(function (a) {
                var tags = a.tags
                    ? '<span class="cell-muted">#' + App.escape(a.tags) + '</span>' : '';
                return '<div class="article-item">'
                    + '<div class="article-title">' + App.escape(a.title) + '</div>'
                    + '<div class="article-summary">' + App.escape(a.summary || '') + '</div>'
                    + '<div class="article-meta">'
                    + '<span class="cell-muted">' + App.escape(a.categoryName || '未分类') + '</span>'
                    + tags
                    + '<span class="cell-muted">浏览 ' + (a.viewCount || 0) + '</span>'
                    + '<span class="cell-muted">' + App.fmtTime(a.publishTime) + '</span>'
                    + '</div></div>';
            }).join('');

            if (!rows) {
                $('#resultList').html('<div class="empty">未找到匹配的已发布内容</div>');
                return;
            }
            $('#resultList').html(rows);
            $('#resultList').append(App.pager(d, function (p) { state.page = p; loadSearch(); }));
        }).catch(function (e) {
            $('#resultList').html('<div class="empty">' + App.escape(e.message) + '</div>');
        });
    }
})();
