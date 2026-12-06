<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<h1 class="page-title">뽑기 기록</h1>

<c:choose>
<c:when test="${result.total == 0}">
	<section class="panel message"><p>저장된 뽑기 기록이 없습니다. 로그인한 상태로 <a href="${ctx}/banner/list.do">시뮬레이터</a>에서 뽑으면 기록됩니다.</p></section>
</c:when>
<c:otherwise>
	<section class="panel">
		<p class="result-info">모두 ${result.total}건</p>
		<table class="table">
			<thead><tr><th>뽑은 일시</th><th>게임</th><th>배너</th><th>방식</th><th>횟수</th><th>최고 등급</th><th>픽업</th><th></th></tr></thead>
			<tbody>
			<c:forEach var="r" items="${result.items}">
				<tr>
					<td><a href="${ctx}/record/detail.do?id=${r.id()}"><c:out value="${r.drawnText()}"/></a></td>
					<td><c:out value="${r.gameName()}"/></td>
					<td><c:out value="${r.bannerName()}"/></td>
					<td>${r.mode() == 'OWN' ? '내 재화' : '자유'}</td>
					<td>${r.pullCount()}회</td>
					<td>${r.topCount()}</td>
					<td>${r.pickupCount()}</td>
					<td>
						<form method="post" action="${ctx}/record/deleteProcess.do"
							onsubmit="return confirm('이 기록을 삭제할까요? 통계에서도 빠지며 되돌릴 수 없습니다.');">
							<input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
							<input type="hidden" name="id" value="${r.id()}">
							<button type="submit" class="button ghost small">삭제</button>
						</form>
					</td>
				</tr>
			</c:forEach>
			</tbody>
		</table>
		<nav class="pager">
			<c:if test="${result.hasPrev}"><a class="button" href="${ctx}/record/list.do?page=${result.page - 1}">이전</a></c:if>
			<span>${result.page} / ${result.totalPages}</span>
			<c:if test="${result.hasNext}"><a class="button" href="${ctx}/record/list.do?page=${result.page + 1}">다음</a></c:if>
		</nav>
	</section>
</c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
