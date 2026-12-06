<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<c:url var="backUrl" value="/banner/list.do">
	<c:param name="game" value="${banner.gameId}"/>
</c:url>
<p class="back-link"><a href="${backUrl}">← 배너 목록</a></p>

<section class="panel">
	<div class="banner-head">
		<span class="badge type"><c:out value="${banner.typeName}"/></span>
		<span class="hint"><c:out value="${banner.gameName}"/></span>
	</div>
	<h1 class="page-title"><c:out value="${banner.name}"/></h1>
	<c:if test="${not empty banner.imagePath}"><img class="banner-art" src="${ctx}/image/view.do?path=${banner.imagePath}" alt="" loading="lazy" onerror="this.remove()"></c:if>
	<c:if test="${fn:startsWith(banner.imagePath, 'bannercn/')}"><p class="hint art-source">중국 서버 공지 그림 · 출처 PRTS(prts.wiki), CC BY-NC-SA</p></c:if>
	<c:if test="${not empty banner.note}"><p class="banner-note"><c:out value="${banner.note}"/></p></c:if>

	<table class="table schedule-table">
		<thead><tr><th>서버</th><th>시작</th><th>종료</th><th>일정</th></tr></thead>
		<tbody>
		<c:set var="hasExpected" value="false"/>
		<c:forEach var="s" items="${banner.schedules}">
			<c:if test="${!s.confirmed}"><c:set var="hasExpected" value="true"/></c:if>
			<tr>
				<td><c:out value="${s.serverName}"/><c:if test="${s.baseServer}"> <span class="hint">(기준)</span></c:if></td>
				<td>${s.startText}</td>
				<td>${s.endText}</td>
				<td>
					<c:choose>
						<c:when test="${s.confirmed}"><span class="badge confirmed">확정</span></c:when>
						<c:otherwise><span class="badge expected">예상</span></c:otherwise>
					</c:choose>
				</td>
			</tr>
		</c:forEach>
		</tbody>
	</table>
	<c:if test="${hasExpected}">
		<p class="hint">예상 일정은 중국 서버 일정으로 계산한 것이라 한국 서버 사정에 따라 바뀔 수 있습니다.</p>
	</c:if>
	<p class="hint">적용 규칙: <c:out value="${banner.ruleName}"/></p>
	<c:url var="simUrl" value="/gacha/simulator.do"><c:param name="banner" value="${banner.id}"/></c:url>
	<p><a class="button" href="${simUrl}">이 배너로 뽑기</a></p>
</section>

<section class="panel">
	<h2 class="section-title">출현 목록 <span class="hint">(${banner.characterCount}명)</span></h2>
	<c:choose>
		<c:when test="${banner.availSource == 'POOL'}">
			<p class="hint">이 배너는 배너별 출현 목록이 없어 배너 종류의 기본 출현 풀을 보여 줍니다.</p>
		</c:when>
		<c:otherwise>
			<c:set var="sourceNotice" value="배너별 출현 목록은 PRTS(prts.wiki)의 데이터를 바탕으로 하며, PRTS 문서의 이용 조건(CC BY-NC-SA)을 따릅니다."/>
		</c:otherwise>
	</c:choose>
	<p class="hint">확률은 1회 뽑기의 기본 확률입니다. 천장으로 올라가는 확률과 보장은 넣지 않았습니다.</p>

	<c:choose>
	<c:when test="${empty banner.rarityGroups}">
		<p class="message">출현 목록이 등록되지 않았습니다.</p>
	</c:when>
	<c:otherwise>
		<c:forEach var="g" items="${banner.rarityGroups}">
			<div class="rarity-group rank-${g.rankNo}">
				<h3 class="rarity-title">
					<c:out value="${g.rarityName}"/>
					<c:if test="${g.baseRate != null}">
						<span class="hint">
							등급 확률 <fmt:formatNumber value="${g.baseRate}" maxFractionDigits="3"/>%
							<c:if test="${not empty g.pickups and g.shareRate != null and g.shareRate > 0}">
								· 픽업 몫 <fmt:formatNumber value="${g.shareRate}" maxFractionDigits="3"/>%
							</c:if>
							· <c:out value="${g.totalCount}"/>명
						</span>
					</c:if>
				</h3>

				<c:if test="${not empty g.pickups}">
					<ul class="chip-list">
					<c:forEach var="ch" items="${g.pickups}">
						<li class="chip pickup rank-${ch.rankNo}">
							<%@ include file="/WEB-INF/views/common/char-img.jspf" %>
							<span class="chip-rarity">픽업</span>
							<c:out value="${ch.name}"/>
							<c:if test="${!ch.released}"><span class="tag-unreleased">한국 미출시</span></c:if>
							<c:if test="${ch.rate != null}"><span class="chip-rate">${ch.rateText}%</span></c:if>
						</li>
					</c:forEach>
					</ul>
				</c:if>

				<c:if test="${not empty g.others}">
					<c:if test="${not empty g.normalOther.rate}">
						<p class="hint">그 밖의 캐릭터 1명당 ${g.normalOther.rateText}%</p>
					</c:if>
					<ul class="name-list">
					<c:forEach var="ch" items="${g.others}">
						<li><%@ include file="/WEB-INF/views/common/char-img.jspf" %><c:out value="${ch.name}"/><c:if test="${!ch.released}"> <span class="tag-unreleased">한국 미출시</span></c:if><c:if test="${ch.weight > 1}"> <span class="hint">×${ch.weight.stripTrailingZeros().toPlainString()} (${ch.rateText}%)</span></c:if></li>
					</c:forEach>
					</ul>
				</c:if>
			</div>
		</c:forEach>
	</c:otherwise>
	</c:choose>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
