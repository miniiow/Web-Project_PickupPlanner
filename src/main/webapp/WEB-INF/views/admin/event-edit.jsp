<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="item" value="${event}"/>
<c:set var="status" value="${not empty formError ? param.status : (empty event ? 'ACTIVE' : event.status)}"/>

<p class="back-link"><a href="${ctx}/admin/event/list.do?game=${game.id}">← 이벤트 목록</a></p>
<h1 class="page-title">${empty event ? '이벤트 추가' : '이벤트 수정'} <span class="hint"><c:out value="${game.name}"/></span></h1>

<c:if test="${not empty flash}"><section class="panel ${flashError ? 'form-error' : 'notice'}"><c:out value="${flash}"/></section></c:if>
<c:if test="${not empty formError}"><section class="panel form-error"><c:out value="${formError}"/></section></c:if>

<section class="panel">
	<form method="post" action="${ctx}/admin/event/save.do" class="stack-form">
		<input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
		<input type="hidden" name="game" value="${game.id}">
		<input type="hidden" name="id" value="${event.id}">
		<label>이벤트 이름
			<input type="text" name="name" maxlength="200" required value="${fn:escapeXml(not empty formError ? param.name : event.name)}">
		</label>
		<label>상태
			<select name="status">
				<option value="ACTIVE" ${status == 'ACTIVE' ? 'selected' : ''}>사용</option>
				<option value="PENDING" ${status == 'PENDING' ? 'selected' : ''}>확인 대기</option>
				<option value="INACTIVE" ${status == 'INACTIVE' ? 'selected' : ''}>사용 안 함</option>
			</select>
		</label>
		<%@ include file="/WEB-INF/views/admin/schedule-fields.jspf" %>
		<fieldset>
			<legend>보상 재화</legend>
			<div class="form-grid">
				<c:forEach var="cur" items="${currencies}">
					<c:set var="amountName" value="amount_${cur.id}"/>
					<label><c:out value="${cur.name}"/>
						<input type="number" name="${amountName}" min="0" value="${fn:escapeXml(not empty formError ? param[amountName] : event.rewards[cur.id])}"></label>
				</c:forEach>
			</div>
		</fieldset>
		<button type="submit" class="button">저장</button>
	</form>
	<c:if test="${not empty event}">
		<form method="post" action="${ctx}/admin/event/delete.do" class="reset-form" onsubmit="return confirm('이 이벤트를 지울까요?');">
			<input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
			<input type="hidden" name="game" value="${game.id}">
			<input type="hidden" name="id" value="${event.id}">
			<button type="submit" class="button ghost">지우기</button>
		</form>
	</c:if>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
