<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<h1 class="page-title">규칙 관리</h1>

<c:if test="${not empty flash}">
	<section class="panel ${flashError ? 'form-error' : 'notice'}"><c:out value="${flash}"/></section>
</c:if>

<c:choose>
<c:when test="${empty games}">
	<section class="panel message"><p>등록된 게임이 없습니다.</p></section>
</c:when>
<c:otherwise>

<form class="panel search-form" method="get" action="${ctx}/admin/rule/list.do">
	<div class="field">
		<label for="game">게임</label>
		<select id="game" name="game" onchange="this.form.submit()">
			<c:forEach var="g" items="${games}">
				<option value="${g.id}" ${g.id == game.id ? 'selected' : ''}><c:out value="${g.name}"/></option>
			</c:forEach>
		</select>
	</div>
	<div class="field field-button">
		<a class="button ghost" href="${ctx}/admin/rule/form.do?game=${game.id}">새 규칙</a>
	</div>
</form>

<table class="table panel admin-table">
	<thead>
		<tr><th>이름</th><th>천장 범위</th><th>천장</th><th>확률 합</th><th>보장</th><th>쓰는 배너</th><th>기본 규칙인 종류</th><th>상태</th></tr>
	</thead>
	<tbody>
	<c:forEach var="r" items="${rules}">
		<tr>
			<td><a href="${ctx}/admin/rule/form.do?id=${r.id()}"><c:out value="${r.name()}"/></a></td>
			<td>${r.pityScope() == 'GROUP' ? '묶음 공유' : '배너별'}<c:if test="${not empty r.groupName()}"> <span class="hint">(<c:out value="${r.groupName()}"/>)</span></c:if></td>
			<td><c:out value="${r.pityRarityName()}"/> ${r.pityStartCount()}회 뒤 +${r.stepText()}%</td>
			<td class="${r.rateOk() ? '' : 'form-error'}">${r.rateSumText()}%</td>
			<td>${r.guaranteeCount()}개</td>
			<td>${r.bannerCount()}개</td>
			<td><c:out value="${empty r.defaultFor() ? '-' : r.defaultFor()}"/></td>
			<td>${r.active() ? '사용' : '사용 안 함'}</td>
		</tr>
	</c:forEach>
	<c:if test="${empty rules}">
		<tr><td colspan="8" class="message">규칙이 없습니다.</td></tr>
	</c:if>
	</tbody>
</table>
<p class="hint">배너 종류의 기본 규칙은 <a href="${ctx}/admin/game/list.do?id=${game.id}#type">게임 설정 → 배너 종류</a>에서 고릅니다.</p>

</c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
