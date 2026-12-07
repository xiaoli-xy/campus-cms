/**
 * 标签云 + 文章检索（丙 · M6）
 * 上下文路径由 search.jsp 注入到 window.CTX。
 *
 * 两种检索入口：
 *   1. 点标签 → GET /api/search/byTag?tagId=  按标签聚合检索
 *   2. 搜索框 → GET /api/search/article?keyword=  标题模糊检索（关键词正好是标签名时也会带出该标签文章）
 */
(function () {
    var CTX = window.CTX || "";

    function esc(s) {
        if (s === null || s === undefined) return "";
        return String(s).replace(/[&<>"']/g, function (c) {
            return {"&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;"}[c];
        });
    }

    // 标签云
    function loadTagList() {
        $.get(CTX + "/api/search/tagCloud", function (list) {
            var $cloud = $("#tagCloud").empty();
            if (!list || list.length === 0) {
                $cloud.html('<span class="muted">暂无标签</span>');
                return;
            }
            list.forEach(function (tag) {
                var $span = $('<span class="tag"></span>')
                    .append(document.createTextNode(tag.tagName))
                    .append('<span class="count">' + (tag.published || 0) + "</span>")
                    .attr("title", "该标签共 " + (tag.total || 0) + " 篇文章，其中已发布 " + (tag.published || 0) + " 篇")
                    .data("tagId", tag.tagId)
                    .data("tagName", tag.tagName);
                $cloud.append($span);
            });
        }).fail(function (xhr) {
            $("#tagCloud").html('<span class="muted">标签加载失败：' + esc(xhr.status) + "</span>");
        });
    }

    function renderItems(items, emptyTip, headTip) {
        var $r = $("#searchResult").empty();
        $("#searchTip").text(headTip || "");
        if (!items || items.length === 0) {
            $r.html('<div class="muted">' + esc(emptyTip || "没有匹配的文章") + "</div>");
            return;
        }
        items.forEach(function (item) {
            var html = '<div class="result-item"><div class="r-title">' + esc(item.title) + "</div>";
            if (item.summary) {
                html += '<div class="r-sum">' + esc(item.summary) + "</div>";
            }
            html += "</div>";
            $r.append(html);
        });
    }

    // 按标签检索
    function searchByTag(tagId, tagName) {
        $("#tagCloud .tag").removeClass("active");
        $("#tagCloud .tag").filter(function () {
            return String($(this).data("tagId")) === String(tagId);
        }).addClass("active");

        $.get(CTX + "/api/search/byTag", {tagId: tagId}, function (res) {
            var tip = "标签「" + (res.tagName || tagName) + "」：已发布 " + (res.published || 0) + " 篇";
            if ((res.total || 0) > (res.published || 0)) {
                tip += "，另有 " + (res.total - res.published) + " 篇未发布（草稿/待审核/已下线）未列出";
            }
            var empty = "该标签下暂无已发布文章";
            if ((res.total || 0) > 0 && (res.published || 0) === 0) {
                empty = "该标签下 " + res.total + " 篇文章都还没发布（草稿/待审核/已下线），发布后才会出现在这里";
            }
            renderItems(res.items, empty, tip);
        }).fail(function (xhr) {
            $("#searchTip").text("按标签检索失败：" + xhr.status);
        });
    }

    function doSearch() {
        var keyword = $("#keyword").val().trim();
        $("#tagCloud .tag").removeClass("active");
        if (!keyword) {
            $("#searchTip").text("请输入关键词");
            $("#searchResult").empty();
            return;
        }
        $.get(CTX + "/api/search/article", {keyword: keyword}, function (items) {
            renderItems(items, "没有标题或标签包含「" + keyword + "」的文章",
                "关键词「" + keyword + "」：" + (items ? items.length : 0) + " 条结果");
        }).fail(function (xhr) {
            $("#searchTip").text("检索失败：" + xhr.status);
        });
    }

    $(function () {
        loadTagList();

        $("#btnSearch").click(doSearch);
        $("#keyword").keydown(function (e) {
            if (e.key === "Enter") doSearch();
        });

        $("#tagCloud").on("click", ".tag", function () {
            var $t = $(this);
            $("#keyword").val($t.data("tagName"));
            searchByTag($t.data("tagId"), $t.data("tagName"));
        });
    });
})();