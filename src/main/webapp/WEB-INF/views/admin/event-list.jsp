<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<h1 class="page-title">이벤트 관리</h1>
<%@ include file="/WEB-INF/views/admin/game-picker.jspf" %>

<c:if test="${not empty game}">
<section class="panel">
	<p>
		<a class="button" href="${ctx}/admin/event/form.do?game=${game.id}">이벤트 추가</a>
		<a href="${ctx}/admin/event/list.do?game=${game.id}">전체</a> ·
		<a href="${ctx}/admin/event/list.do?game=${game.id}&amp;status=PENDING">확인 대기</a> ·
		<a href="${ctx}/admin/event/list.do?game=${game.id}&amp;status=ACTIVE">사용</a>
	</p>
	<p class="hint">"사용" 상태의 이벤트만 재화 플래너에 합산됩니다. 가져온 이벤트는 보상을 넣고 사용으로 바꿔 주세요.</p>
	<c:choose>
	<c:when test="${empty events}"><p class="message">이벤트가 없습니다.</p></c:when>
	<c:otherwise>
	<table class="table">
		<thead><tr><th>이름</th><th>상태</th><c:forEach var="s" items="${servers}"><th><c:out value="${s.name}"/></th></c:forEach><th>보상</th></tr></thead>
		<tbody>
		<c:forEach var="e" items="${events}">
			<tr>
				<td><a href="${ctx}/admin/event/form.do?id=${e.id}"><c:out value="${e.name}"/></a></td>
				<td><c:out value="${e.statusName}"/></td>
				<c:forEach var="s" items="${servers}">
					<c:set var="sch" value="${e.schedules[s.id]}"/>
					<td><c:if test="${not empty sch}">${sch.startText} ~ ${sch.endText}
						<span class="badge ${sch.confirmed ? 'confirmed' : 'expected'}">${sch.confirmed ? '확정' : '예상'}</span></c:if></td>
				</c:forEach>
				<td>${empty e.rewards ? '미입력' : fn:length(e.rewards).toString().concat('종')}</td>
			</tr>
		</c:forEach>
		</tbody>
	</table>
	</c:otherwise>
	</c:choose>
</section>
</c:if>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
