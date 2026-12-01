<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="panel message">
	<h1>안내</h1>
	<p><c:out value="${errorMessage}"/></p>
	<p><a class="button" href="${pageContext.request.contextPath}/banner/list.do">배너 목록으로</a></p>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
