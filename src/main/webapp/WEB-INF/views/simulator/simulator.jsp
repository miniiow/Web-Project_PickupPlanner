<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="walletMode" value="${mode == 'WALLET'}"/>

<c:url var="detailUrl" value="/banner/detail.do"><c:param name="id" value="${banner.id}"/></c:url>
<c:url var="probabilityUrl" value="/probability/form.do"><c:param name="game" value="${banner.gameId}"/><c:param name="banner" value="${banner.id}"/></c:url>
<p class="back-link"><a href="${detailUrl}">← 배너 출현 목록</a> · <a href="${probabilityUrl}">이 배너의 확률 계산</a></p>

<section class="panel">
	<div class="banner-head">
		<span class="badge type"><c:out value="${banner.typeName}"/></span>
		<span class="hint"><c:out value="${banner.gameName}"/></span>
	</div>
	<h1 class="page-title"><c:out value="${banner.name}"/></h1>
	<c:if test="${not empty banner.imagePath}"><img class="banner-art" src="${ctx}/image/view.do?path=${banner.imagePath}" alt="" loading="lazy" onerror="this.remove()"></c:if>
	<c:if test="${fn:startsWith(banner.imagePath, 'bannercn/')}"><p class="hint art-source">중국 서버 공지 그림 · 출처 PRTS(prts.wiki), CC BY-NC-SA</p></c:if>
	<c:if test="${not empty pickups}">
		<ul class="chip-list pickup-line">
		<c:forEach var="ch" items="${pickups}">
			<li class="chip rank-${ch.rankNo}"><%@ include file="/WEB-INF/views/common/char-img.jspf" %><span class="chip-rarity"><c:out value="${ch.rarityName}"/> 픽업</span><c:out value="${ch.name}"/></li>
		</c:forEach>
		</ul>
	</c:if>
</section>

<c:if test="${not empty flash}">
	<section class="panel notice"><c:out value="${flash}"/></section>
</c:if>

<c:choose>
<c:when test="${!sim.pullable}">
	<section class="panel message"><p><c:out value="${sim.problem}"/></p></section>
</c:when>
<c:otherwise>

<div class="sim-layout">
	<div class="sim-side">
		<section class="panel">
			<h2 class="section-title">지금 상태</h2>
			<dl class="state-list">
				<dt>천장</dt>
				<dd>
					<c:out value="${sim.pityRarityName}"/> 없이 <strong>${missCount}</strong>회
					<span class="hint">(다음 <c:out value="${sim.pityRarityName}"/> 확률 <fmt:formatNumber value="${nextPityRate}" maxFractionDigits="2"/>%)</span>
					<div class="hint">
						<c:choose>
							<c:when test="${sim.rule.groupScope}">같은 묶음의 배너와 천장 횟수를 함께 씁니다.</c:when>
							<c:otherwise>이 배너에서만 세는 천장 횟수입니다.</c:otherwise>
						</c:choose>
					</div>
				</dd>
				<dt>이 배너 뽑기</dt>
				<dd><strong>${pullCount}</strong>회</dd>
				<dt>나온 등급</dt>
				<dd>
					<c:forEach var="rc" items="${rarityCounts}" varStatus="st">
						<span class="rank-text rank-${rc.rankNo}"><c:out value="${rc.name}"/> ${rc.value}</span><c:if test="${!st.last}"> · </c:if>
					</c:forEach>
				</dd>
			</dl>
			<c:if test="${not empty guarantees}">
				<h3 class="sub-title">보장</h3>
				<ul class="guarantee-list">
					<c:forEach var="gs" items="${guarantees}">
						<li><strong><c:out value="${gs.name}"/></strong><br><span class="hint"><c:out value="${gs.value}"/></span></li>
					</c:forEach>
				</ul>
			</c:if>
		</section>

		<%-- 시작 상태 설정 (F-12) --%>
		<section class="panel">
			<details>
				<summary class="section-title">시작 상태 정하기</summary>
				<form method="post" action="${ctx}/gacha/start.do" class="stack-form">
					<input type="hidden" name="banner" value="${banner.id}"><input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
					<label>지금 천장 횟수 <span class="hint">(<c:out value="${sim.pityRarityName}"/> 없이 뽑은 횟수, 0~${maxMiss})</span>
						<input type="number" name="miss" min="0" max="${maxMiss}" step="1" value="${missCount}" required>
					</label>
					<label>이 배너에서 이미 뽑은 횟수 <span class="hint">(0~${maxCount})</span>
						<input type="number" name="pulls" min="0" max="${maxCount}" step="1" value="${pullCount}" required>
					</label>
					<c:if test="${not empty pickups}">
						<fieldset>
							<legend>이 배너에서 이미 얻은 픽업</legend>
							<c:forEach var="p" items="${pickups}">
								<label class="check"><input type="checkbox" name="obtained" value="${p.id}" ${obtained.contains(p.id) ? 'checked' : ''}>
									<c:out value="${p.rarityName}"/>&#32;<c:out value="${p.name}"/></label>
							</c:forEach>
						</fieldset>
					</c:if>
					<button type="submit" class="button">적용</button>
					<p class="hint">적용하면 이 배너의 결과와 등급별 횟수는 새로 시작합니다.</p>
				</form>
			</details>
		</section>
	</div>

	<section class="panel sim-actions">
		<%-- 뽑기 방식 (F-13 자유 뽑기, F-14 내 재화로 뽑기) --%>
		<form method="post" action="${ctx}/gacha/mode.do" class="mode-tabs">
			<input type="hidden" name="banner" value="${banner.id}"><input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
			<button type="submit" name="mode" value="FREE" class="tab ${walletMode ? '' : 'active'}">자유 뽑기</button>
			<button type="submit" name="mode" value="WALLET" class="tab ${walletMode ? 'active' : ''}">내 재화로 뽑기</button>
		</form>

		<c:choose>
		<c:when test="${walletMode && !currencySetup.usable}">
			<p class="message">이 게임은 뽑기 비용이 등록되지 않아 내 재화로 뽑을 수 없습니다.</p>
		</c:when>
		<c:when test="${walletMode}">
			<form method="post" action="${ctx}/gacha/wallet.do" class="wallet-form">
				<input type="hidden" name="banner" value="${banner.id}"><input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
				<c:forEach var="cur" items="${currencySetup.currencies}">
					<label><span><c:if test="${not empty cur.imagePath}"><img class="currency-img" src="${ctx}/image/view.do?path=${cur.imagePath}" alt="" onerror="this.remove()"> </c:if><c:out value="${cur.name}"/></span>
						<input type="number" name="cur_${cur.id}" min="0" step="1"
							value="${wallet == null ? '' : wallet.balances[cur.id]}" placeholder="0">
					</label>
				</c:forEach>
				<button type="submit" class="button ghost">재화 저장</button>
			</form>
			<p class="wallet-info">
				<c:choose>
					<c:when test="${wallet == null}">보유 재화를 입력하고 저장하면 그만큼만 뽑을 수 있습니다.</c:when>
					<c:otherwise>지금 재화로 <strong>${pullsAvailable}</strong>회 뽑을 수 있습니다.</c:otherwise>
				</c:choose>
				<span class="hint">뽑기 전용 재화부터 쓰고, 모자라면 환산 비율대로 필요한 만큼만 바꿉니다.</span>
			</p>
			<c:url var="linkUrl" value="/link/form.do"><c:param name="banner" value="${banner.id}"/></c:url>
			<p class="hint"><a href="${linkUrl}">게임 계정에서 보유 재화 가져오기</a> <span class="badge expected">실험적</span></p>
		</c:when>
		<c:otherwise>
			<p class="hint">자유 뽑기는 재화를 쓰지 않고 횟수 제한 없이 뽑습니다.</p>
		</c:otherwise>
		</c:choose>

		<form method="post" action="${ctx}/gacha/pull.do" class="pull-buttons">
			<input type="hidden" name="banner" value="${banner.id}"><input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
			<button type="submit" name="times" value="1" class="button big">1회 뽑기</button>
			<button type="submit" name="times" value="10" class="button big">10회 뽑기</button>
		</form>
		<form method="post" action="${ctx}/gacha/reset.do" class="reset-form"
			onsubmit="return confirm('이 배너의 뽑기 진행을 지울까요?');">
			<input type="hidden" name="banner" value="${banner.id}"><input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
			<button type="submit" class="button ghost">처음부터</button>
		</form>
		<c:choose>
			<c:when test="${not empty sessionScope.loginMember}">
				<p class="hint">천장 상태와 뽑기 기록은 계정에 저장됩니다. 입력한 재화는 로그아웃할 때까지만 유지됩니다.</p>
			</c:when>
			<c:otherwise>
				<p class="hint">로그인하지 않으면 뽑기 상태와 입력한 재화는 브라우저를 닫을 때까지만 유지됩니다.</p>
			</c:otherwise>
		</c:choose>

		<c:if test="${not empty lastResults}">
			<h2 class="section-title">결과 <span class="hint">(${fn:length(lastResults)}회)</span></h2>
			<ol class="result-grid">
				<c:forEach var="r" items="${lastResults}">
					<li class="result-card rank-${r.rankNo} ${r.top ? 'top' : ''}">
						<c:choose>
							<c:when test="${not empty r.imagePath}"><c:set var="imgSrc" value="${ctx}/image/view.do?path=${r.imagePath}"/></c:when>
							<c:otherwise><c:set var="imgSrc" value="${ctx}/img/no-image.svg"/></c:otherwise>
						</c:choose>
						<img class="result-img" src="${imgSrc}" alt="" loading="lazy" onerror="this.onerror=null;this.src='${ctx}/img/no-image.svg'">
						<span class="result-rarity"><c:out value="${r.rarityName}"/></span>
						<span class="result-name"><c:out value="${r.name}"/></span>
						<c:if test="${r.pickup}"><span class="badge pickup">픽업</span></c:if>
						<c:if test="${!r.released}"><span class="tag-unreleased">한국 미출시</span></c:if>
						<c:if test="${not empty r.guarantee}"><span class="result-guarantee" title="${fn:escapeXml(r.guarantee)}">보장</span></c:if>
						<span class="result-no">${r.pullNo}회째</span>
					</li>
					<c:forEach var="b" items="${r.bonuses}">
						<li class="result-card bonus rank-${b.rankNo()}">
							<c:choose>
								<c:when test="${not empty b.imagePath()}"><c:set var="imgSrc" value="${ctx}/image/view.do?path=${b.imagePath()}"/></c:when>
								<c:otherwise><c:set var="imgSrc" value="${ctx}/img/no-image.svg"/></c:otherwise>
							</c:choose>
							<img class="result-img" src="${imgSrc}" alt="" loading="lazy" onerror="this.onerror=null;this.src='${ctx}/img/no-image.svg'">
							<span class="result-rarity"><c:out value="${b.rarityName()}"/></span>
							<span class="result-name"><c:out value="${b.name()}"/></span>
							<span class="result-guarantee" title="${fn:escapeXml(b.description())}">추가 지급</span>
							<span class="result-no">${r.pullNo}회 보상</span>
						</li>
					</c:forEach>
				</c:forEach>
			</ol>
		</c:if>
	</section>
</div>

<%-- 획득 목록: 이 배너에서 지금까지 나온 캐릭터 --%>
<c:if test="${not empty obtainedGroups}">
	<section class="panel obtained">
		<h2 class="section-title">획득한 캐릭터
			<span class="hint">(<c:set var="kinds" value="0"/><c:forEach var="og" items="${obtainedGroups}"><c:set var="kinds" value="${kinds + fn:length(og.characters())}"/></c:forEach>${kinds}종 · 총 ${pullCount}회)</span></h2>
		<c:forEach var="og" items="${obtainedGroups}">
			<div class="obtained-group rank-${og.rankNo()}">
				<h3 class="rarity-title rank-text rank-${og.rankNo()}"><c:out value="${og.rarityName()}"/> <span class="hint">${fn:length(og.characters())}종 · ${og.total()}회</span></h3>
				<ul class="obtained-grid">
				<c:forEach var="oc" items="${og.characters()}">
					<li class="obtained-card rank-${oc.rankNo} ${oc.pickup ? 'pickup' : ''}">
						<c:choose>
							<c:when test="${not empty oc.imagePath}"><c:set var="ocImg" value="${ctx}/image/view.do?path=${oc.imagePath}"/></c:when>
							<c:otherwise><c:set var="ocImg" value="${ctx}/img/no-image.svg"/></c:otherwise>
						</c:choose>
						<img src="${ocImg}" alt="" loading="lazy" onerror="this.onerror=null;this.src='${ctx}/img/no-image.svg'">
						<span class="obtained-name"><c:out value="${oc.name}"/></span>
						<span class="obtained-count">×${oc.count}</span>
						<c:if test="${oc.pickup}"><span class="badge pickup">픽업</span></c:if>
						<c:if test="${!oc.released}"><span class="tag-unreleased">한국 미출시</span></c:if>
					</li>
				</c:forEach>
				</ul>
			</div>
		</c:forEach>
		<p class="hint">"처음부터"를 누르거나 시작 상태를 적용하면 획득 목록도 새로 시작합니다.</p>
	</section>
</c:if>

</c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
