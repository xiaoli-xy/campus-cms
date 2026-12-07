<%--
    公共页脚（被各页面通过 <%@ include file="common/layout-bottom.jsp" %> 静态包含）
    职责：关闭 <main> 与布局容器，引入公共脚本与页面脚本。

    页面脚本通过 pageJs 变量指定，例如：
        <c:set var="pageJs" value="category"/>
--%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
    </main>
</div>

<script src="${ctx}/static/lib/jquery3.7.1.js?v=${buildVersion}"></script>
<script src="${ctx}/static/lib/sweetalert2/sweetalert2.all.min.js?v=${buildVersion}"></script>
<script src="${ctx}/static/js/common.js?v=${buildVersion}"></script>
<c:if test="${not empty pageJs}">
    <script src="${ctx}/static/js/${pageJs}.js?v=${buildVersion}"></script>
</c:if>
</body>
</html>
