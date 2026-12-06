<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<p class="back-link"><a href="${ctx}/record/list.do">← 뽑기 기록</a></p>

<c:choose>
<c:when test="${record == null}">
	<section class="panel message"><p>없거나 접근할 수 없는 기록입니다.</p></section>
</c:when>
<c:otherwise>
	<section class="panel">
		<h1 class="page-title"><c:out value="${record.bannerName()}"/></h1>
		<dl class="state-list">
			<dt>게임</dt><dd><c:out value="${record.gameName()}"/></dd>
			<dt>뽑은 일시</dt><dd><c:out value="${record.drawnText()}"/></dd>
			<dt>방식</dt><dd>${record.mode() == 'OWN' ? '내 재화로 뽑기' : '자유 뽑기'} · ${record.pullCount()}회</dd>
			<dt>시작 상태</dt><dd>천장 ${record.startMissCount()}회 · 이 배너에서 ${record.startPullCount()}회 뽑은 뒤</dd>
		</dl>
	</section>
	<section class="panel">
		<ol class="result-grid">
			<c:forEach var="r" items="${results}">
				<li class="result-card rank-${r.rankNo()}">
					<c:choose>
						<c:when test="${not empty r.imagePath()}"><c:set var="imgSrc" value="${ctx}/image/view.do?path=${r.imagePath()}"/></c:when>
						<c:otherwise><c:set var="imgSrc" value="${ctx}/img/no-image.svg"/></c:otherwise>
					</c:choose>
					<img class="result-img" src="${imgSrc}" alt="" loading="lazy" onerror="this.onerror=null;this.src='${ctx}/img/no-image.svg'">
					<span class="result-rarity"><c:out value="${r.rarityName()}"/></span>
					<span class="result-name"><c:out value="${r.name()}"/></span>
					<c:if test="${r.pickup()}"><span class="badge pickup">픽업</span></c:if>
					<c:if test="${!r.released()}"><span class="tag-unreleased">한국 미출시</span></c:if>
					<span class="result-no">${record.startPullCount() + r.seq()}회째</span>
				</li>
			</c:forEach>
		</ol>
	</section>
</c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
