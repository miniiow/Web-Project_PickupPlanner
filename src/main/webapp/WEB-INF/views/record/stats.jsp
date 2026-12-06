<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<h1 class="page-title">뽑기 통계</h1>

<c:choose>
<c:when test="${empty types}">
	<section class="panel message"><p>저장된 뽑기 기록이 없어 통계를 낼 수 없습니다.</p></section>
</c:when>
<c:otherwise>
	<section class="panel">
		<form method="get" action="${ctx}/record/stats.do" class="search-form">
			<div class="field">
				<label for="type">게임 - 배너 종류</label>
				<select id="type" name="type" onchange="this.form.submit()">
					<c:forEach var="t" items="${types}">
						<option value="${t.id}" ${t.id == selectedType ? 'selected' : ''}><c:out value="${t.name}"/></option>
					</c:forEach>
				</select>
			</div>
			<button type="submit" class="button">보기</button>
		</form>
	</section>

	<section class="panel">
		<h2 class="section-title">최고 등급이 나오기까지 <span class="hint">(모두 ${stats.pulls()}회)</span></h2>
		<c:choose>
			<c:when test="${stats.top().hits() == 0}">
				<p class="message">최고 등급이 나온 기록이 없어 평균을 낼 수 없습니다.</p>
			</c:when>
			<c:otherwise>
				<p class="big-result">평균 <strong>${stats.top().averageText()}회</strong>에 한 번</p>
				<p class="hint">최고 등급 ${stats.top().hits()}번 기준. 각 기록의 시작 천장 횟수부터 셉니다.</p>
				<c:if test="${stats.top().hits() < fewHits}"><p class="hint">나온 횟수가 ${fewHits}번보다 적어 평균이 크게 달라질 수 있습니다.</p></c:if>
			</c:otherwise>
		</c:choose>
	</section>

	<section class="panel">
		<h2 class="section-title">설정 확률과 실제 결과</h2>
		<c:if test="${stats.pulls() < fewPulls}">
			<p class="hint">뽑은 횟수가 ${fewPulls}회보다 적어 실제 비율이 설정 확률과 많이 다를 수 있습니다.</p>
		</c:if>
		<table class="table">
			<thead><tr><th>등급</th><th>나온 횟수</th><th>실제 비율</th><th>설정 확률</th></tr></thead>
			<tbody>
			<c:forEach var="r" items="${stats.rates()}">
				<tr class="rate-row" data-name="${fn:escapeXml(r.rarityName())}" data-actual="${r.actual()}" data-configured="${r.configured()}">
					<td class="rank-text rank-${r.rankNo()}"><c:out value="${r.rarityName()}"/></td>
					<td>${r.count()}</td>
					<td>${r.actualText()}</td>
					<td>${r.configuredText()}</td>
				</tr>
			</c:forEach>
			</tbody>
		</table>
		<p class="hint">설정 확률은 배너 종류의 기본 규칙에 있는 등급 확률이며, 천장·보장으로 오르는 몫은 넣지 않았습니다.</p>
		<div class="chart-box"><canvas id="rates"></canvas></div>
	</section>

	<script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.1/dist/chart.umd.min.js"></script>
	<script>
	(function () {
		var el = document.getElementById('rates');
		if (!window.Chart) { el.parentNode.remove(); return; }
		var rows = Array.prototype.slice.call(document.querySelectorAll('.rate-row'));
		var pick = function (key) { return rows.map(function (row) { return row.dataset[key] === '' ? null : Number(row.dataset[key]); }); };
		Chart.defaults.color = '#8e99a6';
		Chart.defaults.borderColor = '#29313b';
		new Chart(el, {
			type: 'bar',
			data: {
				labels: rows.map(function (row) { return row.dataset.name; }),
				datasets: [
					{ label: '실제 비율(%)', data: pick('actual'), backgroundColor: '#23ade5' },
					{ label: '설정 확률(%)', data: pick('configured'), backgroundColor: '#4a535f' }
				]
			},
			options: { maintainAspectRatio: false, scales: { y: { beginAtZero: true } } }
		});
	})();
	</script>
</c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
