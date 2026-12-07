/**
 * 文章编辑（甲·M1 文章内容管理）
 *
 * 新增时只保存为草稿；发布必须走「提交审核 → 两级审批」。
 * 编辑已存在的文章时必须带上 version，否则服务端无法检测并发修改。
 */
(function () {
    'use strict';

    var articleId = new URLSearchParams(window.location.search).get('id');
    var isEdit = !!articleId;
    var currentVersion = null;
    var currentStatus = null;
    var allTags = [];

    App.init().then(function () {
        App.bindShell();
        var $main = App.main();

        $main.html(
            '<div class="page-head">'
            + '  <div><h2 class="page-title" id="pageTitle">'
            + (isEdit ? '编辑文章' : '写文章') + '</h2>'
            + '    <div class="page-desc" id="statusHint"></div></div>'
            + '  <div>'
            + '    <button class="btn" id="btnBack">返回列表</button>'
            + '    <button class="btn btn-primary" id="btnSave">保存草稿</button>'
            + '  </div>'
            + '</div>'

            + '<div class="card">'
            + '  <div class="form-row">'
            + '    <div class="field" style="flex:1 1 60%"><label>标题 *</label>'
            + '      <input id="fTitle" type="text" maxlength="200" placeholder="请输入文章标题"></div>'
            + '    <div class="field"><label>所属栏目 *</label><select id="fCategory"></select></div>'
            + '    <div class="field"><label>置顶</label>'
            + '      <select id="fTop"><option value="0">不置顶</option><option value="1">置顶</option></select></div>'
            + '  </div>'
            + '  <div class="form-row">'
            + '    <div class="field full"><label>摘要</label>'
            + '      <input id="fSummary" type="text" maxlength="500" placeholder="可选，列表页会展示"></div>'
            + '  </div>'
            + '  <div class="form-row">'
            + '    <div class="field full"><label>正文 *（支持 HTML）</label>'
            + '      <textarea id="fContent" style="min-height:320px" placeholder="&lt;p&gt;正文内容…&lt;/p&gt;"></textarea></div>'
            + '  </div>'
            + '  <div class="form-row">'
            + '    <div class="field full"><label>标签</label>'
            + '      <div id="tagBox" class="tag-cloud"><span class="cell-muted">加载中…</span></div></div>'
            + '  </div>'
            + '</div>'
        );

        $('#btnBack').on('click', function () { window.location.href = App.CTX + '/article'; });
        $('#btnSave').on('click', save);

        loadCategories();
        loadTags();
        if (isEdit) { loadArticle(); }
    }).catch(function () { });

    function loadCategories() {
        // 用树形接口，把多级栏目按缩进展示，长列表里也能看出层级
        App.get('/categories/tree').then(function (tree) {
            var options = '<option value="">请选择栏目</option>';
            (function walk(nodes, depth) {
                (nodes || []).forEach(function (c) {
                    var prefix = new Array(depth + 1).join('　') + (depth > 0 ? '└ ' : '');
                    if (c.status === 1) {
                        options += '<option value="' + c.categoryId + '">'
                            + prefix + App.escape(c.categoryName) + '</option>';
                    }
                    walk(c.children, depth + 1);
                });
            })(tree, 0);
            $('#fCategory').html(options);
        });
    }

    function loadTags() {
        App.get('/tags').then(function (list) {
            allTags = list || [];
            renderTags([]);
        });
    }

    function renderTags(selectedIds) {
        var chips = allTags.map(function (t) {
            var active = selectedIds.indexOf(t.tagId) >= 0 ? ' active' : '';
            return '<span class="cloud-item' + active + '" data-tag="' + t.tagId + '">'
                + App.escape(t.tagName) + '</span>';
        }).join('');

        // 「+ 其他」：列表里没有合适的标签时，直接新建一个
        var addBtn = App.hasPerm('tag:manage')
            ? '<span class="cloud-item cloud-add" id="tagAdd">+ 其他</span>'
            : '';

        if (!chips && !addBtn) {
            $('#tagBox').html('<span class="cell-muted">还没有可选标签</span>');
            return;
        }
        $('#tagBox').html(chips + addBtn);

        $('#tagBox').find('.cloud-item[data-tag]').on('click', function () {
            $(this).toggleClass('active');
        });
        $('#tagAdd').on('click', addTag);
    }

    /** 弹窗输入新标签名，创建成功后自动选中 */
    function addTag() {
        Swal.fire({
            title: '新建标签',
            input: 'text',
            inputPlaceholder: '输入标签名称，如：人工智能',
            showCancelButton: true,
            confirmButtonText: '创建',
            cancelButtonText: '取消',
            inputValidator: function (v) {
                if (!v || !v.trim()) { return '标签名称不能为空'; }
                if (v.trim().length > 20) { return '标签名称不能超过 20 个字'; }
                return null;
            }
        }).then(function (r) {
            if (!r.isConfirmed) { return; }
            var name = r.value.trim();
            var keep = selectedTagIds();
            App.post('/tags', {tagName: name}).then(function (newId) {
                return App.get('/tags').then(function (list) {
                    allTags = list || [];
                    if (newId && keep.indexOf(Number(newId)) < 0) {
                        keep.push(Number(newId));
                    }
                    renderTags(keep);
                });
            }).catch(App.err);
        });
    }

    function selectedTagIds() {
        var ids = [];
        $('#tagBox').find('.cloud-item.active').each(function () {
            ids.push(Number($(this).data('tag')));
        });
        return ids;
    }

    function loadArticle() {
        // 用 /edit 取数：不累加浏览量，避免作者改稿把自己的文章刷成热门
        App.get('/articles/' + articleId + '/edit').then(function (a) {
            currentVersion = a.version;
            currentStatus = a.status;
            $('#fTitle').val(a.title);
            $('#fCategory').val(String(a.categoryId));
            $('#fTop').val(String(a.isTop === 1 ? 1 : 0));
            $('#fSummary').val(a.summary || '');
            $('#fContent').val(a.content || '');
            $('#statusHint').html('当前状态：' + App.statusBadge(a.status)
                + '　版本号：' + a.version);

            if (a.status === 1 || a.status === 2) {
                $('#btnSave').prop('disabled', true)
                    .attr('title', '审批中的文章不能编辑');
                $('#statusHint').append('　<span class="cell-muted">（审批中不可编辑）</span>');
            }

            renderTags(a.tagIds || []);
        }).catch(App.err);
    }

    function save() {
        var title = $.trim($('#fTitle').val());
        var categoryId = $('#fCategory').val();
        var content = $.trim($('#fContent').val());

        if (!title) { App.err({message: '标题不能为空'}); return; }
        if (!categoryId) { App.err({message: '请选择所属栏目'}); return; }
        if (!content) { App.err({message: '正文不能为空'}); return; }

        var payload = {
            title: title,
            categoryId: Number(categoryId),
            summary: $.trim($('#fSummary').val()),
            content: content,
            isTop: Number($('#fTop').val()),
            tagIds: selectedTagIds()
        };

        if (isEdit) {
            payload.version = currentVersion;
            App.put('/articles/' + articleId, payload).then(function () {
                // 编辑保存后，如果还是草稿 / 已驳回，顺手引导去提交审核，
                // 否则用户容易停在"改完了但没提交"的状态
                if (currentStatus === 0 || currentStatus === 4) {
                    Swal.fire({
                        icon: 'success',
                        title: '已保存',
                        text: '文章已保存并生成新版本。要发布还需要提交审核。',
                        showCancelButton: true,
                        confirmButtonText: '现在提交审核',
                        cancelButtonText: '继续编辑'
                    }).then(function (r) {
                        if (r.isConfirmed) {
                            App.put('/articles/batch-submit', [Number(articleId)]).then(function () {
                                App.ok('已提交审核');
                                window.location.href = App.CTX + '/article';
                            }).catch(App.err);
                        } else {
                            loadArticle();
                        }
                    });
                } else {
                    App.ok('已保存，并生成新版本快照');
                    loadArticle();
                }
            }).catch(App.err);
        } else {
            App.post('/articles', payload).then(function (newId) {
                Swal.fire({
                    icon: 'success',
                    title: '已保存为草稿',
                    text: '要发布还需要提交审核，由栏目编辑初审、总编终审。',
                    showCancelButton: true,
                    confirmButtonText: '现在提交审核',
                    cancelButtonText: '稍后再说'
                }).then(function (r) {
                    if (r.isConfirmed) {
                        App.put('/articles/batch-submit', [newId]).then(function () {
                            App.ok('已提交审核');
                            window.location.href = App.CTX + '/article';
                        }).catch(App.err);
                    } else {
                        window.location.href = App.CTX + '/article';
                    }
                });
            }).catch(App.err);
        }
    }
})();
