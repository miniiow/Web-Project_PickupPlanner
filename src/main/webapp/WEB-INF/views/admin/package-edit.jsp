<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="item" value="${pkg}"/>
<c:set var="retry" value="${not empty formError}"/>
<c:set var="kind" value="${retry ? param.kind : (empty pkg ? 'LIMITED' : pkg.kind)}"/>
<c:set var="status" value="${retry ? param.status : (empty pkg ? 'ACTIVE' : pkg.status)}"/>
<c:set var="eventId" value="${retry ? param.event : pkg.eventId}"/>

<p class="back-link"><a href="${ctx}/admin/package/list.do?game=${game.id}">← 패키지 목록</a></p>
<h1 class="page-title">${empty pkg ? '패키지 추가' : '패키지 수정'} <span class="hint"><c:out value="${game.name}"/></span></h1>

<c:if test="${not empty flash}"><section class="panel ${flashError ? 'form-error' : 'notice'}"><c:out value="${flash}"/></section></c:if>
<c:if test="${retry}"><section class="panel form-error"><c:out value="${formError}"/></section></c:if>

<section class="panel">
	<form method="post" action="${ctx}/admin/package/save.do" class="stack-form">
		<input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
		<input type="hidden" name="game" value="${game.id}">
		<input type="hidden" name="id" value="${pkg.id}">
		<label>패키지 이름
			<input type="text" name="name" maxlength="200" required value="${fn:escapeXml(retry ? param.name : pkg.name)}"></label>
		<div class="form-grid">
			<label>구분
				<select name="kind">
					<option value="LIMITED" ${kind == 'LIMITED' ? 'selected' : ''}>기간 한정</option>
					<option value="PERMANENT" ${kind == 'PERMANENT' ? 'selected' : ''}>상시</option>
				</select></label>
			<label>상태
				<select name="status">
					<option value="ACTIVE" ${status == 'ACTIVE' ? 'selected' : ''}>사용</option>
					<option value="PENDING" ${status == 'PENDING' ? 'selected' : ''}>확인 대기</option>
					<option value="INACTIVE" ${status == 'INACTIVE' ? 'selected' : ''}>사용 안 함</option>
				</select></label>
			<label>금액(원)
				<input type="number" name="price" min="0" required value="${fn:escapeXml(retry ? param.price : pkg.price)}"></label>
			<label>구매 횟수 제한 <span class="hint">(없으면 비움)</span>
				<input type="number" name="limit" min="1" value="${fn:escapeXml(retry ? param.limit : pkg.purchaseLimit)}"></label>
			<label>함께 파는 이벤트
				<select name="event">
					<option value="">없음</option>
					<c:forEach var="e" items="${events}"><option value="${e.id}" ${eventId == e.id ? 'selected' : ''}><c:out value="${e.name}"/></option></c:forEach>
				</select></label>
		</div>
		<p class="hint">기준 서버의 판매 기간이 필요합니다. 상시 패키지는 끝을 비울 수 있습니다.</p>
		<%@ include file="/WEB-INF/views/admin/schedule-fields.jspf" %>
		<fieldset>
			<legend>구성 재화</legend>
			<div class="form-grid">
				<c:forEach var="cur" items="${currencies}">
					<c:set var="amountName" value="amount_${cur.id}"/>
					<label><c:out value="${cur.name}"/>
						<input type="number" name="${amountName}" min="0" value="${fn:escapeXml(retry ? param[amountName] : pkg.items[cur.id])}"></label>
				</c:forEach>
			</div>
		</fieldset>
		<button type="submit" class="button">저장</button>
	</form>
	<c:if test="${not empty pkg}">
		<form method="post" action="${ctx}/admin/package/delete.do" class="reset-form" onsubmit="return confirm('이 패키지를 지울까요?');">
			<input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
			<input type="hidden" name="game" value="${game.id}">
			<input type="hidden" name="id" value="${pkg.id}">
			<button type="submit" class="button ghost">지우기</button>
		</form>
	</c:if>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
