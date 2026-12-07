/**
 * 文章预览（甲·M1 文章内容管理）
 *
 * 以普通网页的方式完整展示一篇内容：标题、元信息、摘要、正文、标签。
 * 取数走 /articles/{id}/edit（不累加浏览量），避免自己看自己的稿子刷高浏览数。
 */
(function () {
    'use strict';

    var articleId = new URLSearchParams(window.location.search).get('id');

    App.init().then(function () {
        App.bindShell();
        var $main = App.main();

        if (!articleId) {
            $main.html('<div class="card"><div class="empty">缺少文章 ID</div></div>');
            return;
        }

        $main.html(
            '<div class="page-head"><div style="min-width:0">'
            + '  <h2 class="page-title" id="vTitle">正在加载…</h2>'
            + '  <div class="page-desc" id="vMeta"></div>'
            + '</div>'
            + '<div style="display:flex;gap:8px;flex-shrink:0">'
            + '  <button class="btn" id="btnBack">返回列表</button>'
            + '  <button class="btn btn-primary" id="btnEdit">编辑文章</button>'
            + '</div></div>'

            + '<div class="card">'
            + '  <div id="vBody"><div class="loading">加载中…</div></div>'
            + '</div>'
        );

        $('#btnBack').on('click', function () {
            window.location.href = App.CTX + '/article';
        });
        $('#btnEdit').on('click', function () {
            window.location.href = App.CTX + '/article/edit?id=' + articleId;
        });

        load();
    }).catch(function () { });

    function load() {
        // /edit 接口返回完整详情但不计数，适合预览与编辑页
        App.get('/articles/' + articleId + '/edit').then(function (a) {
            document.title = a.title + ' · 校园资讯内容管理系统';
            $('#vTitle').text(a.title);
            $('#vMeta').html(
                App.statusBadge(a.status)
                + '　<span class="cell-muted">' + App.escape(a.categoryName || '未分类') + '</span>'
                + '　<span class="cell-muted">' + App.escape(a.authorName || '-') + '</span>'
                + '　<span class="cell-muted">浏览 ' + (a.viewCount || 0) + '</span>'
                + (a.publishTime
                    ? '　<span class="cell-muted">发布于 ' + App.fmtTime(a.publishTime) + '</span>'
                    : '　<span class="cell-muted">尚未发布</span>')
            );

            // 审批中的文章不能编辑，与编辑页保持一致
            if (a.status === 1 || a.status === 2) {
                $('#btnEdit').prop('disabled', true).attr('title', '审批中的文章不能编辑');
            }

            $('#vBody').html(
                (a.summary ? '<div class="article-lead">' + App.escape(a.summary) + '</div>' : '')
                + '<article class="article-full">'
                + (a.content && $.trim(a.content).length
                    ? a.content
                    : '<p class="cell-muted">（本篇暂无正文）</p>')
                + '</article>'
                + '<div class="article-tags" id="vTags"></div>'
            );

            renderTags(a.tagIds || []);
        }).catch(function (e) {
            $('#vBody').html('<div class="empty">' + App.escape(e.message || '加载失败') + '</div>');
        });
    }

    function renderTags(ids) {
        if (!ids.length) {
            $('#vTags').remove();
            return;
        }
        App.get('/tags').then(function (list) {
            var map = {};
            (list || []).forEach(function (t) {
                map[t.tagId] = t.tagName;
            });
            var chips = ids.map(function (id) {
                return map[id] ? '<span class="tag-chip">' + App.escape(map[id]) + '</span>' : '';
            }).join('');
            if (chips) {
                $('#vTags').html('<span class="cell-muted">标签：</span>' + chips);
            } else {
                $('#vTags').remove();
            }
        }).catch(function () {
            $('#vTags').remove();
        });
    }
})();
