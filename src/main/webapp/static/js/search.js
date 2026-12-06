/**
 * 标签与内容检索（丙·M6 标签与内容检索）
 *
 * 标签云按引用次数映射字号；点击标签看该标签下的已发布文章；
 * 也支持关键词全文检索（标题 / 摘要 / 正文）。
 */
(function () {
    'use strict';

    var mode = 'keyword';       // keyword | tag
    var currentTagId = null;
    var currentKeyword = '';
    var state = {page: 1, size: 8};
    var tags = [];

    App.init().then(function () {
        App.bindShell();
        var $main = App.main();

        $main.html(
            '<div class="page-head"><div>'
            + '<h2 class="page-title">标签与内容检索</h2>'
            + '<div class="page-desc">只展示已发布内容；标签字号按引用次数映射</div>'
            + '</div></div>'

            + '<div class="card">'
            + '  <h3 class="card-title">内容搜索</h3>'
            + '  <div class="toolbar">'
            + '    <div class="field" style="flex:1 1 320px"><label>关键词</label>'
            + '      <input id="fKeyword" type="text" placeholder="标题、摘要或正文中的关键词"></div>'
            + '    <button class="btn btn-primary" id="btnSearch">搜索</button>'
            + '    <button class="btn" id="btnClear">重置</button>'
            + '  </div>'
            + '  <h3 class="card-title" style="margin-top:18px">标签云</h3>'
            + '  <div id="cloud" class="tag-cloud"><span class="cell-muted">加载中…</span></div>'
            + '  <div id="tagAdmin" style="margin-top:14px"></div>'
            + '</div>'

            + '<div class="card">'
            + '  <h3 class="card-title"><span id="resultTitle">搜索结果</span>'
            + '    <span class="cell-muted" id="resultInfo"></span></h3>'
            + '  <div id="resultBox"><div class="empty">输入关键词或点击标签开始检索</div></div>'
            + '  <div id="pagerBox"></div>'
            + '</div>'
        );

        $('#btnSearch').on('click', function () {
            currentKeyword = $.trim($('#fKeyword').val());
            if (!currentKeyword) {
                App.err({message: '请输入关键词'});
                return;
            }
            mode = 'keyword';
            currentTagId = null;
            state.page = 1;
            highlightTag(null);
            load();
        });

        $('#fKeyword').on('keydown', function (e) {
            if (e.key === 'Enter') { $('#btnSearch').trigger('click'); }
        });

        $('#btnClear').on('click', function () {
            $('#fKeyword').val('');
            currentKeyword = '';
            currentTagId = null;
            mode = 'keyword';
            highlightTag(null);
            $('#resultBox').html('<div class="empty">输入关键词或点击标签开始检索</div>');
            $('#pagerBox').empty();
            $('#resultInfo').text('');
            $('#resultTitle').text('搜索结果');
        });

        loadTags();
    }).catch(function () { });

    function loadTags() {
        App.get('/tags/cloud').then(function (list) {
            tags = list || [];
            renderCloud();
            renderTagAdmin();
        });
    }

    function renderCloud() {
        if (tags.length === 0) {
            $('#cloud').html('<span class="cell-muted">还没有被引用的标签</span>');
            return;
        }
        var max = Math.max.apply(null, tags.map(function (t) { return t.useCount || 1; }));

        $('#cloud').html(tags.map(function (t) {
            // 字号 13–26px，按引用次数线性映射
            var ratio = max <= 1 ? 0.5 : (t.useCount / max);
            var size = Math.round(13 + ratio * 13);
            return '<span class="cloud-item" data-tag="' + t.tagId + '" '
                + 'style="font-size:' + size + 'px;color:' + (t.tagColor || '#2c5545') + '" '
                + 'title="引用 ' + t.useCount + ' 次">' + App.escape(t.tagName) + '</span>';
        }).join(''));

        $('#cloud').find('.cloud-item').on('click', function () {
            var id = Number($(this).data('tag'));
            currentTagId = id;
            mode = 'tag';
            state.page = 1;
            highlightTag(id);
            load();
        });
    }

    function highlightTag(tagId) {
        $('#cloud').find('.cloud-item').each(function () {
            $(this).toggleClass('active', tagId !== null && Number($(this).data('tag')) === tagId);
        });
    }

    function renderTagAdmin() {
        if (!App.hasPerm('tag:manage')) {
            $('#tagAdmin').empty();
            return;
        }
        $('#tagAdmin').html(
            '<div class="toolbar">'
            + '  <div class="field"><label>新增标签</label>'
            + '    <input id="newTagName" type="text" maxlength="30" placeholder="标签名"></div>'
            + '  <div class="field"><label>颜色</label>'
            + '    <input id="newTagColor" type="color" value="#2c5545" style="padding:2px;height:36px"></div>'
            + '  <button class="btn btn-primary" id="btnAddTag">添加</button>'
            + '</div>'
        );
        $('#btnAddTag').on('click', addTag);
    }

    function addTag() {
        var name = $.trim($('#newTagName').val());
        if (!name) {
            App.err({message: '标签名不能为空'});
            return;
        }
        App.post('/tags', {tagName: name, tagColor: $('#newTagColor').val()}).then(function () {
            App.ok('标签已添加');
            $('#newTagName').val('');
            loadTags();
        }).catch(App.err);
    }

    function load() {
        $('#resultBox').html('<div class="loading">检索中…</div>');
        $('#pagerBox').empty();

        var promise;
        var title;
        if (mode === 'tag') {
            promise = App.get('/tags/' + currentTagId + '/articles', {page: state.page, size: state.size});
            var tag = tags.filter(function (t) { return t.tagId === currentTagId; })[0];
            title = '标签「' + (tag ? tag.tagName : currentTagId) + '」下的文章';
        } else {
            promise = App.get('/search', {keyword: currentKeyword, page: state.page, size: state.size});
            title = '「' + currentKeyword + '」的搜索结果';
        }
        $('#resultTitle').text(title);

        promise.then(function (d) {
            $('#resultInfo').text('共 ' + d.total + ' 条');
            renderResults(d);
            $('#pagerBox').empty().append(App.pager(d, function (p) {
                state.page = p;
                load();
            }));
        }).catch(function (e) {
            $('#resultBox').html('<div class="empty">' + App.escape(e.message) + '</div>');
        });
    }

    function renderResults(d) {
        var rows = (d.records || []).map(function (a) {
            var tagHtml = (a.tagNames || '').split(',').filter(Boolean).map(function (t) {
                return '<span class="tag-chip">' + App.escape(t) + '</span>';
            }).join('');

            var summary = a.summary
                ? App.escape(a.summary)
                : App.escape((a.title || '').substring(0, 60));

            return '<div style="padding:14px 0;border-bottom:1px solid #ebe6db">'
                + '<div style="display:flex;justify-content:space-between;gap:12px">'
                + '  <span class="cell-title" style="font-size:15px">' + App.escape(a.title) + '</span>'
                + '  <span class="cell-muted" style="white-space:nowrap">浏览 ' + (a.viewCount || 0) + '</span>'
                + '</div>'
                + '<div class="cell-muted" style="margin:6px 0">' + summary + '</div>'
                + '<div style="display:flex;justify-content:space-between;align-items:center">'
                + '  <span>' + tagHtml + '</span>'
                + '  <span class="cell-muted">' + App.escape(a.categoryName || '-') + ' · '
                + App.escape(a.authorName || '-') + ' · ' + App.fmtTime(a.publishTime || a.createTime) + '</span>'
                + '</div></div>';
        }).join('');

        $('#resultBox').html(rows || '<div class="empty">没有匹配的内容</div>');
    }
})();
