<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<h1 class="page-title">배너 관리</h1>

<c:if test="${not empty flash}">
	<section class="panel ${flashError ? 'form-error' : 'notice'}"><c:out value="${flash}"/></section>
</c:if>

<c:choose>
<c:when test="${empty games}">
	<section class="panel message"><p>등록된 게임이 없습니다.</p></section>
</c:when>
<c:otherwise>

<form class="panel search-form" method="get" action="${ctx}/admin/banner/list.do">
	<div class="field">
		<label for="game">게임</label>
		<select id="game" name="game" onchange="this.form.submit()">
			<c:forEach var="g" items="${games}">
				<option value="${g.id}" ${g.id == game.id ? 'selected' : ''}><c:out value="${g.name}"/></option>
			</c:forEach>
		</select>
	</div>
	<div class="field">
		<label for="status">상태</label>
		<select id="status" name="status">
			<option value="">전체</option>
			<c:forEach var="st" items="${statuses}">
				<option value="${st}" ${st == status ? 'selected' : ''}><%@ include file="/WEB-INF/views/admin/status-label.jspf" %></option>
			</c:forEach>
		</select>
	</div>
	<div class="field field-wide">
		<label for="q">배너 이름</label>
		<input id="q" name="q" type="search" maxlength="50" value="${fn:escapeXml(keyword)}">
	</div>
	<div class="field field-button">
		<button type="submit" class="button">찾기</button>
	</div>
	<div class="field field-button">
		<c:url var="newUrl" value="/admin/banner/form.do"><c:param name="game" value="${game.id}"/></c:url>
		<a class="button ghost" href="${newUrl}">새 배너</a>
	</div>
</form>

<p class="result-info">배너 ${result.total}개 <span class="hint">(일정은 기준 서버 기준)</span></p>

<table class="table panel admin-table">
	<thead>
		<tr><th>이름</th><th>종류</th><th>상태</th><th>기준 서버 일정</th><th>픽업</th><th>출현 목록</th></tr>
	</thead>
	<tbody>
	<c:forEach var="b" items="${result.items}">
		<c:url var="editUrl" value="/admin/banner/form.do"><c:param name="id" value="${b.id}"/></c:url>
		<tr>
			<td><a href="${editUrl}"><c:out value="${b.name}"/></a></td>
			<td><c:out value="${b.typeName}"/></td>
			<td><c:set var="st" value="${b.status}"/><span class="badge status-${fn:toLowerCase(b.status)}"><%@ include file="/WEB-INF/views/admin/status-label.jspf" %></span></td>
			<td>
				<c:choose>
					<c:when test="${b.hasSchedule}">${b.startText} ~ ${b.endText} <span class="hint">${b.confirmed ? '확정' : '예상'}</span></c:when>
					<c:otherwise><span class="hint">없음</span></c:otherwise>
				</c:choose>
			</td>
			<td>${b.pickupCount}명</td>
			<td>
				<c:choose>
					<c:when test="${b.availCount > 0}">${b.availCount}명</c:when>
					<c:otherwise><span class="hint">기본 풀</span></c:otherwise>
				</c:choose>
			</td>
		</tr>
	</c:forEach>
	<c:if test="${empty result.items}">
		<tr><td colspan="6" class="message">조건에 맞는 배너가 없습니다.</td></tr>
	</c:if>
	</tbody>
</table>

<c:if test="${result.totalPages > 1}">
	<nav class="pager">
		<c:url var="pageBase" value="/admin/banner/list.do">
			<c:param name="game" value="${game.id}"/>
			<c:param name="status" value="${status}"/>
			<c:param name="q" value="${keyword}"/>
		</c:url>
		<c:if test="${result.hasPrev}"><a class="button" href="${pageBase}&amp;page=${result.page - 1}">이전</a></c:if>
		<span>${result.page} / ${result.totalPages}</span>
		<c:if test="${result.hasNext}"><a class="button" href="${pageBase}&amp;page=${result.page + 1}">다음</a></c:if>
	</nav>
</c:if>

</c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
