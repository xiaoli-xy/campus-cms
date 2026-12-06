/**
 * 标签云 + 文章检索（丙 · M6）
 * 上下文路径由 search.jsp 注入到 window.CTX。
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
        $.get(CTX + "/api/tag/list", function (list) {
            var $cloud = $("#tagCloud").empty();
            if (!list || list.length === 0) {
                $cloud.html('<span class="muted">暂无标签</span>');
                return;
            }
            list.forEach(function (tag) {
                if (tag.status === 0) return; // 已停用标签不展示
                var $span = $('<span class="tag"></span>')
                    .append(document.createTextNode(tag.tagName))
                    .append('<span class="count">' + (tag.useCount || 0) + "</span>")
                    .attr("title", "按标签名检索相关文章")
                    .data("tagName", tag.tagName);
                $cloud.append($span);
            });
        }).fail(function (xhr) {
            $("#tagCloud").html('<span class="muted">标签加载失败：' + esc(xhr.status) + "</span>");
        });
    }

    function renderResult(titles, emptyTip) {
        var $r = $("#searchResult").empty();
        if (!titles || titles.length === 0) {
            $r.html('<div class="muted">' + esc(emptyTip || "没有匹配的文章") + "</div>");
            return;
        }
        titles.forEach(function (t) {
            $r.append('<div class="result-item">' + esc(t) + "</div>");
        });
        $("#searchTip").text("共 " + titles.length + " 条结果");
    }

    function doSearch() {
        var keyword = $("#keyword").val().trim();
        if (!keyword) {
            $("#searchTip").text("请输入关键词");
            $("#searchResult").empty();
            return;
        }
        $.get(CTX + "/api/search/article", {keyword: keyword}, function (titles) {
            // 后端返回 List<String>（文章标题）
            renderResult(titles, "没有标题包含「" + keyword + "」的文章");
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
            var name = $(this).data("tagName");
            $("#keyword").val(name);
            doSearch();
        });
    });
})();