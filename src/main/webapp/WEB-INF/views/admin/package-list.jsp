<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<h1 class="page-title">패키지 관리</h1>
<%@ include file="/WEB-INF/views/admin/game-picker.jspf" %>

<c:if test="${not empty game}">
<section class="panel">
	<p><a class="button" href="${ctx}/admin/package/form.do?game=${game.id}">패키지 추가</a></p>
	<c:choose>
	<c:when test="${empty packages}"><p class="message">패키지가 없습니다.</p></c:when>
	<c:otherwise>
	<table class="table">
		<thead><tr><th>이름</th><th>구분</th><th>금액(원)</th><th>구매 제한</th><th>상태</th><c:forEach var="s" items="${servers}"><th><c:out value="${s.name}"/></th></c:forEach></tr></thead>
		<tbody>
		<c:forEach var="p" items="${packages}">
			<tr>
				<td><a href="${ctx}/admin/package/form.do?id=${p.id}"><c:out value="${p.name}"/></a></td>
				<td>${p.kindName}</td>
				<td>${p.price}</td>
				<td>${empty p.purchaseLimit ? '없음' : p.purchaseLimit}</td>
				<td>${p.statusName}</td>
				<c:forEach var="s" items="${servers}">
					<c:set var="sch" value="${p.schedules[s.id]}"/>
					<td><c:if test="${not empty sch}">${sch.startText} ~ ${sch.endText}
						<span class="badge ${sch.confirmed ? 'confirmed' : 'expected'}">${sch.confirmed ? '확정' : '예상'}</span></c:if></td>
				</c:forEach>
			</tr>
		</c:forEach>
		</tbody>
	</table>
	</c:otherwise>
	</c:choose>
</section>
</c:if>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
