const basePath = "${pageContext.request.contextPath}";

// 页面加载获取全部标签
window.onload = function () {
    loadTagList();
};

// 加载标签云
function loadTagList() {
    fetch(basePath + "/api/tag/list")
        .then(res => res.json())
        .then(tagList => {
            const cloudDom = document.getElementById("tagCloud");
            cloudDom.innerHTML = "";
            tagList.forEach(tag => {
                const span = document.createElement("span");
                span.className = "tag";
                span.innerText = tag.tagName;
                // 点击标签，按标签检索（后续扩展）
                span.onclick = () => {
                    alert("选中标签：" + tag.tagName);
                };
                cloudDom.appendChild(span);
            })
        })
        .catch(err => console.error("加载标签失败", err));
}

// 文章搜索
function doSearch() {
    const keyword = document.getElementById("keyword").value.trim();
    const resultDom = document.getElementById("searchResult");
    resultDom.innerHTML = "<div>检索接口待完善</div>";
}
