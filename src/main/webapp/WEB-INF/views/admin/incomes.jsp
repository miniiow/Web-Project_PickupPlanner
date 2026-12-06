<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="csrf" value="${sessionScope.csrfToken}"/>

<h1 class="page-title">정기 수입 관리</h1>
<%@ include file="/WEB-INF/views/admin/game-picker.jspf" %>

<c:if test="${not empty game}">
<section class="panel">
	<p class="hint">재화 플래너가 매일·매주(월요일)·매월(1일)에 받는 양으로 합산합니다. 종료일을 비우면 계속 받습니다.</p>
	<table class="table setting-table">
		<thead><tr><th>이름</th><th>재화</th><th>수량</th><th>주기</th><th>시작일</th><th>종료일</th><th>사용</th><th></th></tr></thead>
		<tbody>
		<c:forEach var="v" items="${incomes}">
			<c:set var="f" value="inc${v.id}"/>
			<tr>
				<td><input form="${f}" type="text" name="name" maxlength="100" value="${fn:escapeXml(v.name)}" required></td>
				<td><select form="${f}" name="currency">
					<c:forEach var="cur" items="${currencies}"><option value="${cur.id}" ${cur.id == v.currencyId ? 'selected' : ''}><c:out value="${cur.name}"/></option></c:forEach>
				</select></td>
				<td><input form="${f}" type="number" name="amount" min="0" value="${v.amount}" class="short" required></td>
				<td><select form="${f}" name="period">
					<option value="DAILY" ${v.periodType == 'DAILY' ? 'selected' : ''}>매일</option>
					<option value="WEEKLY" ${v.periodType == 'WEEKLY' ? 'selected' : ''}>매주</option>
					<option value="MONTHLY" ${v.periodType == 'MONTHLY' ? 'selected' : ''}>매월</option>
				</select></td>
				<td><input form="${f}" type="date" name="start" value="${v.startDate}" required></td>
				<td><input form="${f}" type="date" name="end" value="${v.endDate}"></td>
				<td><input form="${f}" type="checkbox" name="active" value="Y" ${v.active ? 'checked' : ''}></td>
				<td>
					<form id="${f}" method="post" action="${ctx}/admin/income/save.do" class="inline-form">
						<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${game.id}"><input type="hidden" name="id" value="${v.id}">
						<button type="submit" class="button small">저장</button>
						<button type="submit" class="button ghost small" formaction="${ctx}/admin/income/delete.do" formnovalidate
							onclick="return confirm('이 정기 수입을 지울까요?');">지우기</button>
					</form>
				</td>
			</tr>
		</c:forEach>
		<tr class="new-row">
			<td><input form="incNew" type="text" name="name" maxlength="100" placeholder="새 수입 이름" required></td>
			<td><select form="incNew" name="currency">
				<c:forEach var="cur" items="${currencies}"><option value="${cur.id}"><c:out value="${cur.name}"/></option></c:forEach>
			</select></td>
			<td><input form="incNew" type="number" name="amount" min="0" class="short" required></td>
			<td><select form="incNew" name="period"><option value="DAILY">매일</option><option value="WEEKLY">매주</option><option value="MONTHLY">매월</option></select></td>
			<td><input form="incNew" type="date" name="start" required></td>
			<td><input form="incNew" type="date" name="end"></td>
			<td><input form="incNew" type="checkbox" name="active" value="Y" checked></td>
			<td><form id="incNew" method="post" action="${ctx}/admin/income/save.do" class="inline-form">
				<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${game.id}">
				<button type="submit" class="button small">추가</button>
			</form></td>
		</tr>
		</tbody>
	</table>
</section>
</c:if>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
