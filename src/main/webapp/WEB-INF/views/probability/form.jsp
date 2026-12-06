<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<h1 class="page-title">획득 확률 계산</h1>

<section class="panel">
	<form method="get" action="${ctx}/probability/form.do" class="search-form">
		<c:if test="${fn:length(games) > 1}">
			<div class="field"><label for="game">게임</label>
				<select id="game" name="game" onchange="this.form.querySelectorAll('[name=banner]').forEach(function(r){r.checked=false});this.form.submit()">
					<c:forEach var="g" items="${games}"><option value="${g.id}" ${g.id == gameId ? 'selected' : ''}><c:out value="${g.name}"/></option></c:forEach>
				</select></div>
		</c:if>
		<div class="field field-wide"><span class="field-label" id="banner-label">배너</span>
			<c:set var="selectedBannerId" value="${sim.detail.id}"/>
			<%@ include file="/WEB-INF/views/common/banner-picker.jspf" %></div>
		<button type="submit" class="button">배너 고르기</button>
	</form>
	<c:if test="${empty banners}"><p class="message">등록된 배너가 없습니다.</p></c:if>
</section>

<c:if test="${not empty sim}">
<c:choose>
<c:when test="${!sim.pullable}">
	<section class="panel message">확률을 계산할 수 없는 배너입니다. <c:out value="${sim.problem}"/></section>
</c:when>
<c:when test="${empty pickups}">
	<section class="panel message">이 배너에는 픽업 캐릭터가 없어 계산할 수 없습니다.</section>
</c:when>
<c:otherwise>
<c:if test="${not empty flash}"><section class="panel notice"><c:out value="${flash}"/></section></c:if>
<c:if test="${currencySetup.usable}">
<section class="panel">
	<h2 class="section-title">보유 재화 <span class="hint">(시뮬레이터에서 뽑아도 여기는 줄지 않습니다)</span></h2>
	<form method="post" action="${ctx}/probability/wallet.do" class="wallet-form">
		<input type="hidden" name="banner" value="${sim.detail.id}"><input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
		<c:forEach var="cur" items="${currencySetup.currencies}">
			<label><span><c:if test="${not empty cur.imagePath}"><img class="currency-img" src="${ctx}/image/view.do?path=${cur.imagePath}" alt="" onerror="this.remove()"> </c:if><c:out value="${cur.name}"/></span>
				<input type="number" name="cur_${cur.id}" min="0" step="1" value="${wallet == null ? '' : wallet.balances[cur.id]}" placeholder="0"></label>
		</c:forEach>
		<button type="submit" class="button small">저장</button>
	</form>
	<p class="wallet-info">
		<c:choose>
			<c:when test="${wallet == null}">직접 입력해 저장하거나 게임에서 가져오면 그 재화로 확률을 계산합니다.</c:when>
			<c:otherwise>지금 재화로 <strong>${pullsAvailable}회</strong> 뽑을 수 있습니다.</c:otherwise>
		</c:choose>
	</p>
	<c:url var="linkUrl" value="/link/form.do"><c:param name="banner" value="${sim.detail.id}"/><c:param name="from" value="probability"/></c:url>
	<p><a href="${linkUrl}">게임 계정에서 가져오기 (실험적)</a></p>
	<c:if test="${empty sessionScope.loginMember}"><p class="hint">로그인하면 보유 재화가 계정에 저장되어 다음에도 남습니다.</p></c:if>
</section>
</c:if>
<section class="panel">
	<h2 class="section-title"><c:out value="${sim.detail.name}"/></h2>
	<c:if test="${not empty sim.detail.imagePath}"><img class="banner-art" src="${ctx}/image/view.do?path=${sim.detail.imagePath}" alt="" loading="lazy" onerror="this.remove()"></c:if>
	<c:if test="${fn:startsWith(sim.detail.imagePath, 'bannercn/')}"><p class="hint art-source">중국 서버 공지 그림 · 출처 PRTS(prts.wiki), CC BY-NC-SA</p></c:if>
	<c:if test="${not empty formError}"><p class="form-error"><c:out value="${formError}"/></p></c:if>
	<form method="get" action="${ctx}/probability/form.do" class="stack-form">
		<input type="hidden" name="banner" value="${sim.detail.id}">
		<input type="hidden" name="calc" value="1">
		<fieldset>
			<legend>목표 픽업 (여러 명이면 한 명이라도 얻을 확률)</legend>
			<c:forEach var="p" items="${pickups}" varStatus="st">
				<label class="check"><input type="checkbox" name="target" value="${p.id}"
					${targetIds.contains(p.id) || (empty param.calc && st.first) ? 'checked' : ''}>
					<c:set var="ch" value="${p}"/><%@ include file="/WEB-INF/views/common/char-img.jspf" %><c:out value="${p.rarityName}"/>&#32;<c:out value="${p.name}"/></label>
			</c:forEach>
		</fieldset>
		<div class="form-grid">
			<label>지금 천장 횟수 (<c:out value="${sim.pityRarityName}"/> 없이 뽑은 횟수)
				<input type="number" name="miss" min="0" step="1" value="${fn:escapeXml(empty param.miss ? '0' : param.miss)}" required></label>
			<label>이 배너에서 이미 뽑은 횟수
				<input type="number" name="done" min="0" step="1" value="${fn:escapeXml(empty param.done ? '0' : param.done)}" required></label>
			<label>뽑을 수 있는 횟수
				<input type="number" name="count" min="0" max="3000" step="1" value="${fn:escapeXml(param.count)}" placeholder="${empty pullsAvailable ? '' : '비우면 보유 재화로 계산'}"></label>
			<label>목표 확률(%) — 필요한 횟수를 알고 싶을 때
				<input type="number" name="goal" min="0" max="100" step="any" value="${fn:escapeXml(param.goal)}" placeholder="예: 90"></label>
		</div>
		<fieldset>
			<legend>이 배너에서 이미 얻은 픽업</legend>
			<c:forEach var="p" items="${pickups}">
				<label class="check"><input type="checkbox" name="obtained" value="${p.id}" ${obtainedIds.contains(p.id) ? 'checked' : ''}>
					<c:set var="ch" value="${p}"/><%@ include file="/WEB-INF/views/common/char-img.jspf" %><c:out value="${p.rarityName}"/>&#32;<c:out value="${p.name}"/></label>
			</c:forEach>
		</fieldset>
		<button type="submit" class="button">계산</button>
	</form>
</section>

<c:if test="${not empty chartLabels}">
<section class="panel">
	<h2 class="section-title">결과</h2>
	<c:if test="${not empty percent}">
		<p class="big-result">${fromHoldings ? '보유 재화로 ' : ''}${count}번 뽑으면 목표를 얻을 확률 <strong>${percent}%</strong></p>
	</c:if>
	<c:if test="${goalAsked}">
		<c:choose>
			<c:when test="${not empty needed}"><p class="big-result">확률 ${goalText}% 이상이 되려면 <strong>${needed}번</strong> 뽑아야 합니다.</p></c:when>
			<c:otherwise><p class="message">이 규칙으로는 3000번 안에 ${goalText}%에 도달할 수 없습니다.</p></c:otherwise>
		</c:choose>
	</c:if>
	<canvas id="curve" height="110" data-labels="${chartLabels}" data-values="${chartValues}"></canvas>
	<p class="hint">입력한 상태에서 시작해 그 횟수 안에 목표를 한 번이라도 얻을 확률입니다. 배너의 확률·천장·보장 규칙 데이터로 계산합니다.</p>
</section>
<script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.1/dist/chart.umd.min.js"></script>
<script>
(function () {
	var el = document.getElementById('curve');
	if (!window.Chart) { el.remove(); return; }
	Chart.defaults.color = '#8e99a6';
	Chart.defaults.borderColor = '#29313b';
	new Chart(el, {
		type: 'line',
		data: {
			labels: el.dataset.labels.split(','),
			datasets: [{ label: '누적 획득 확률(%)', data: el.dataset.values.split(',').map(Number),
				borderColor: '#23ade5', pointRadius: 0, tension: 0 }]
		},
		options: { animation: false, scales: { y: { min: 0, max: 100 }, x: { title: { display: true, text: '뽑기 횟수' } } } }
	});
})();
</script>
</c:if>
</c:otherwise>
</c:choose>
</c:if>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
