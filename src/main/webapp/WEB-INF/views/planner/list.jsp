<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<h1 class="page-title">저장한 재화 계획</h1>

<c:choose>
<c:when test="${empty plans}">
	<section class="panel message"><p>저장한 계획이 없습니다. <a href="${ctx}/planner/form.do">재화 플래너</a>에서 계산한 뒤 저장할 수 있습니다.</p></section>
</c:when>
<c:otherwise>
	<section class="panel">
		<table class="table">
			<thead><tr><th>저장한 일시</th><th>이름</th><th>게임</th><th>목표 배너</th><th></th></tr></thead>
			<tbody>
			<c:forEach var="p" items="${plans}">
				<tr>
					<td><c:out value="${p.createdText()}"/></td>
					<td><c:out value="${empty p.name() ? '(이름 없음)' : p.name()}"/></td>
					<td><c:out value="${p.gameName()}"/></td>
					<td><c:out value="${p.bannerName()}"/></td>
					<td><a class="button small" href="${ctx}/planner/load.do?id=${p.id()}">불러오기</a></td>
				</tr>
			</c:forEach>
			</tbody>
		</table>
		<p class="hint">불러오면 지금 등록된 일정과 데이터로 다시 계산합니다.</p>
	</section>
</c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
