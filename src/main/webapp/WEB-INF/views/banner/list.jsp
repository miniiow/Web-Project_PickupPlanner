<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<h1 class="page-title">배너 목록</h1>

<c:choose>
<c:when test="${empty games}">
	<section class="panel message"><p>등록된 게임이 없습니다.</p></section>
</c:when>
<c:when test="${empty servers}">
	<section class="panel message"><p><c:out value="${game.name}"/>에 등록된 서버가 없습니다.</p></section>
</c:when>
<c:otherwise>

<form class="panel search-form" method="get" action="${ctx}/banner/list.do">
	<div class="field">
		<label for="game">게임</label>
		<select id="game" name="game" onchange="this.form.submit()">
			<c:forEach var="g" items="${games}">
				<option value="${g.id}" ${g.id == game.id ? 'selected' : ''}><c:out value="${g.name}"/></option>
			</c:forEach>
		</select>
	</div>
	<div class="field">
		<label for="server">서버</label>
		<select id="server" name="server">
			<c:forEach var="s" items="${servers}">
				<option value="${s.id}" ${s.id == server.id ? 'selected' : ''}><c:out value="${s.name}"/></option>
			</c:forEach>
		</select>
	</div>
	<div class="field">
		<label for="type">배너 종류</label>
		<select id="type" name="type">
			<option value="">전체</option>
			<c:forEach var="t" items="${types}">
				<option value="${t.id}" ${t.id == search.typeId ? 'selected' : ''}><c:out value="${t.name}"/></option>
			</c:forEach>
		</select>
	</div>
	<div class="field">
		<label for="period">기간</label>
		<select id="period" name="period">
			<option value="">전체</option>
			<c:forEach var="p" items="${periods}">
				<option value="${p}" ${p == search.period ? 'selected' : ''}>${p.label}</option>
			</c:forEach>
		</select>
	</div>
	<div class="field field-wide">
		<label for="q">배너·캐릭터 이름</label>
		<input id="q" name="q" type="search" maxlength="50" value="<c:out value='${search.keyword}'/>" placeholder="예: 스테인리스">
	</div>
	<div class="field field-button">
		<button type="submit" class="button">찾기</button>
	</div>
</form>

<p class="result-info">
	<c:out value="${server.name}"/> 일정 기준, 배너 ${result.total}개
	<c:if test="${!server.base}"><span class="hint">(기준 서버가 아닌 일정을 보고 있습니다)</span></c:if>
</p>

<c:choose>
<c:when test="${empty result.items}">
	<section class="panel message"><p>조건에 맞는 배너가 없습니다.</p></section>
</c:when>
<c:otherwise>
	<c:set var="hasExpected" value="false"/>
	<ul class="banner-list">
	<c:forEach var="b" items="${result.items}">
		<c:if test="${!b.confirmed}"><c:set var="hasExpected" value="true"/></c:if>
		<li class="panel banner-item">
			<div class="banner-head">
				<span class="badge type">${fn:escapeXml(b.typeName)}</span>
				<span class="badge period ${fn:toLowerCase(b.period)}">${b.period.label}</span>
				<c:choose>
					<c:when test="${b.confirmed}"><span class="badge confirmed">확정</span></c:when>
					<c:otherwise><span class="badge expected">예상</span></c:otherwise>
				</c:choose>
			</div>
			<h2 class="banner-name">
				<c:url var="detailUrl" value="/banner/detail.do">
					<c:param name="id" value="${b.id}"/>
					<c:param name="server" value="${server.id}"/>
				</c:url>
				<a href="${detailUrl}"><c:out value="${b.name}"/></a>
			</h2>
			<c:url var="simUrl" value="/gacha/simulator.do"><c:param name="banner" value="${b.id}"/></c:url>
			<p class="banner-date">${b.startText} ~ ${b.endText}
				· <a href="${detailUrl}">출현 목록</a> · <a href="${simUrl}">뽑기</a></p>
			<c:if test="${not empty b.note}"><p class="banner-note"><c:out value="${b.note}"/></p></c:if>
			<c:choose>
				<c:when test="${empty b.pickups}"><p class="hint">픽업 캐릭터가 아직 등록되지 않았습니다.</p></c:when>
				<c:otherwise>
					<ul class="chip-list">
					<c:forEach var="ch" items="${b.pickups}">
						<li class="chip rank-${ch.rankNo}">
							<%@ include file="/WEB-INF/views/common/char-img.jspf" %>
							<span class="chip-rarity"><c:out value="${ch.rarityName}"/></span>
							<c:out value="${ch.name}"/>
							<c:if test="${!ch.released}"><span class="tag-unreleased">한국 미출시</span></c:if>
						</li>
					</c:forEach>
					</ul>
				</c:otherwise>
			</c:choose>
		</li>
	</c:forEach>
	</ul>

	<c:if test="${hasExpected}">
		<p class="hint">예상 일정은 중국 서버 일정으로 계산한 것이라 한국 서버 사정에 따라 바뀔 수 있습니다.</p>
	</c:if>

	<c:if test="${result.totalPages > 1}">
		<nav class="pager">
			<c:url var="pageBase" value="/banner/list.do">
				<c:param name="game" value="${game.id}"/>
				<c:param name="server" value="${server.id}"/>
				<c:param name="type" value="${search.typeId}"/>
				<c:param name="period" value="${search.period}"/>
				<c:param name="q" value="${search.keyword}"/>
			</c:url>
			<c:if test="${result.hasPrev}"><a class="button" href="${pageBase}&amp;page=${result.page - 1}">이전</a></c:if>
			<span>${result.page} / ${result.totalPages}</span>
			<c:if test="${result.hasNext}"><a class="button" href="${pageBase}&amp;page=${result.page + 1}">다음</a></c:if>
		</nav>
	</c:if>
</c:otherwise>
</c:choose>

</c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
