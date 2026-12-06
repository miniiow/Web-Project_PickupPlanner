<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="csrf" value="${sessionScope.csrfToken}"/>

<h1 class="page-title">오리지늄 판매 구간 관리</h1>
<%@ include file="/WEB-INF/views/admin/game-picker.jspf" %>

<c:if test="${not empty game}">
<section class="panel">
	<p class="hint">유료로 파는 재화의 금액 구간입니다. 재화 플래너에서 개수를 골라 더합니다. 저장한 계획에 쓰인 구간은 지우는 대신 사용 안 함이 됩니다.</p>
	<table class="table setting-table">
		<thead><tr><th>이름</th><th>재화</th><th>금액(원)</th><th>얻는 수량</th><th>사용</th><th></th></tr></thead>
		<tbody>
		<c:forEach var="v" items="${products}">
			<c:set var="f" value="prd${v.id}"/>
			<tr>
				<td><input form="${f}" type="text" name="name" maxlength="100" value="${fn:escapeXml(v.name)}" required></td>
				<td><select form="${f}" name="currency">
					<c:forEach var="cur" items="${currencies}"><option value="${cur.id}" ${cur.id == v.currencyId ? 'selected' : ''}><c:out value="${cur.name}"/></option></c:forEach>
				</select></td>
				<td><input form="${f}" type="number" name="price" min="0" value="${v.price}" class="short" required></td>
				<td><input form="${f}" type="number" name="amount" min="0" value="${v.amount}" class="short" required></td>
				<td><input form="${f}" type="checkbox" name="active" value="Y" ${v.active ? 'checked' : ''}></td>
				<td>
					<form id="${f}" method="post" action="${ctx}/admin/product/save.do" class="inline-form">
						<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${game.id}"><input type="hidden" name="id" value="${v.id}">
						<button type="submit" class="button small">저장</button>
						<button type="submit" class="button ghost small" formaction="${ctx}/admin/product/delete.do" formnovalidate
							onclick="return confirm('이 판매 구간을 지울까요?');">지우기</button>
					</form>
				</td>
			</tr>
		</c:forEach>
		<tr class="new-row">
			<td><input form="prdNew" type="text" name="name" maxlength="100" placeholder="새 구간 이름" required></td>
			<td><select form="prdNew" name="currency">
				<c:forEach var="cur" items="${currencies}"><option value="${cur.id}"><c:out value="${cur.name}"/></option></c:forEach>
			</select></td>
			<td><input form="prdNew" type="number" name="price" min="0" class="short" required></td>
			<td><input form="prdNew" type="number" name="amount" min="0" class="short" required></td>
			<td><input form="prdNew" type="checkbox" name="active" value="Y" checked></td>
			<td><form id="prdNew" method="post" action="${ctx}/admin/product/save.do" class="inline-form">
				<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${game.id}">
				<button type="submit" class="button small">추가</button>
			</form></td>
		</tr>
		</tbody>
	</table>
</section>
</c:if>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
