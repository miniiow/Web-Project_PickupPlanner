<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<h1 class="page-title">재화 플래너</h1>

<section class="panel">
	<form method="get" action="${ctx}/planner/form.do" class="search-form">
		<c:if test="${fn:length(games) > 1}">
			<div class="field"><label for="game">게임</label>
				<select id="game" name="game" onchange="this.form.querySelectorAll('[name=banner]').forEach(function(r){r.checked=false});this.form.submit()">
					<c:forEach var="g" items="${games}"><option value="${g.id}" ${g.id == game.id ? 'selected' : ''}><c:out value="${g.name}"/></option></c:forEach>
				</select></div>
		</c:if>
		<div class="field field-wide"><span class="field-label" id="banner-label">목표 배너</span>
			<c:set var="selectedBannerId" value="${banner.id}"/>
			<%@ include file="/WEB-INF/views/common/banner-picker.jspf" %></div>
		<button type="submit" class="button">배너 고르기</button>
	</form>
	<c:if test="${empty banners}"><p class="message">선택할 배너가 없습니다.</p></c:if>
</section>

<c:if test="${not empty banner}">
<c:set var="period" value="${choices.period()}"/>

<section class="panel planner-banner">
	<%-- 배너 이미지를 등록하지 않았으면 픽업 캐릭터 이미지를 보인다. --%>
	<c:choose>
		<c:when test="${not empty banner.imagePath}">
			<img class="banner-img" src="${ctx}/image/view.do?path=${banner.imagePath}" alt="" onerror="this.onerror=null;this.src='${ctx}/img/no-image.svg'">
		</c:when>
		<c:when test="${not empty pickups}">
			<div class="banner-pickups"><c:forEach var="ch" items="${pickups}"><%@ include file="/WEB-INF/views/common/char-img.jspf" %></c:forEach></div>
		</c:when>
	</c:choose>
	<div>
		<h2 class="section-title"><c:out value="${banner.name}"/>
			<span class="badge ${banner.confirmed ? 'confirmed' : 'expected'}">${banner.confirmed ? '확정' : '예상'}</span></h2>
		<p>${banner.startText} ~ ${banner.endText}</p>
		<p>계산 기간 <strong>${period.today()}</strong> ~ <strong>${period.target()}</strong> (${period.days()}일)</p>
		<c:if test="${period.past()}"><p class="form-error">목표 날짜가 지나 계산 기간이 없습니다. 0일로 계산합니다.</p></c:if>
		<c:if test="${!banner.confirmed}"><p class="hint">예상 일정은 중국 서버 일정으로 계산한 것이라 한국 서버 사정에 따라 바뀔 수 있습니다.</p></c:if>
		<c:if test="${fn:startsWith(banner.imagePath, 'bannercn/')}"><p class="hint art-source">중국 서버 공지 그림 · 출처 PRTS(prts.wiki), CC BY-NC-SA</p></c:if>
	</div>
</section>

<c:if test="${not empty formError}"><section class="panel form-error"><c:out value="${formError}"/></section></c:if>

<%-- 계산한 뒤에는 항목을 바꾸면 바로 다시 계산한다(F-26). --%>
<c:set var="auto" value="${param.calc == '1' ? 'this.form.submit()' : ''}"/>
<form method="get" action="${ctx}/planner/form.do" class="stack-form planner-form">
	<input type="hidden" name="game" value="${game.id}">
	<input type="hidden" name="banner" value="${banner.id}">
	<input type="hidden" name="calc" value="1">
	<c:forEach var="id" items="${input.excludedEvents}"><input type="hidden" name="exEvent" value="${id}"></c:forEach>

	<section class="panel">
		<h2 class="section-title">목표 날짜와 보유 재화</h2>
		<label>목표 날짜
			<select name="basis" onchange="${auto}">
				<option value="START" ${input.basis == 'START' ? 'selected' : ''}>배너 시작일</option>
				<option value="END" ${input.basis == 'END' ? 'selected' : ''}>배너 종료일</option>
			</select></label>
		<div class="form-grid">
			<c:forEach var="cur" items="${setup.currencies}">
				<c:set var="field" value="cur_${cur.id}"/>
				<label><span><c:if test="${not empty cur.imagePath}"><img class="currency-img" src="${ctx}/image/view.do?path=${cur.imagePath}" alt="" onerror="this.remove()"> </c:if><c:out value="${cur.name}"/></span>
					<input type="number" name="${field}" min="0" step="1" placeholder="0"
						value="${fn:escapeXml(not empty formError ? param[field] : input.amounts[cur.id])}"></label>
			</c:forEach>
		</div>
	</section>

	<section class="panel">
		<h2 class="section-title">정기 수입·이벤트</h2>
		<label class="check"><input type="checkbox" name="income" value="Y" ${input.includeIncome ? 'checked' : ''} onchange="${auto}"> 정기 수입 포함</label>
		<p class="hint">내일부터 목표 날짜까지 매일 받는 것은 날마다, 매주는 월요일, 매월은 1일에 받는 것으로 셉니다.</p>
		<c:if test="${!choices.hasIncome()}"><p class="message">등록된 정기 수입이 없어 0으로 계산합니다.</p></c:if>
		<label class="check"><input type="checkbox" name="events" value="Y" ${input.includeEvents ? 'checked' : ''} onchange="${auto}"> 이벤트 보상 포함</label>
		<c:choose>
			<c:when test="${empty choices.events()}"><p class="message">계산 기간 안에 끝나는 이벤트가 없습니다.</p></c:when>
			<c:otherwise>
				<fieldset>
					<legend>목표 날짜 안에 끝나는 이벤트</legend>
					<c:forEach var="e" items="${choices.events()}">
						<input type="hidden" name="shownEvent" value="${e.event().id}">
						<label class="check"><input type="checkbox" name="event" value="${e.event().id}" ${input.excludedEvents.contains(e.event().id) ? '' : 'checked'} onchange="${auto}">
							<c:out value="${e.event().name}"/>
							<span class="hint">${e.schedule().startText} ~ ${e.schedule().endText}</span>
							<span class="badge ${e.schedule().confirmed ? 'confirmed' : 'expected'}">${e.schedule().confirmed ? '확정' : '예상'}</span></label>
					</c:forEach>
				</fieldset>
			</c:otherwise>
		</c:choose>
	</section>

	<section class="panel">
		<h2 class="section-title">유료 상품 <span class="hint">(고르지 않으면 무과금으로 계산합니다)</span></h2>
		<label class="check"><input type="checkbox" name="packages" value="Y" ${input.includePackages ? 'checked' : ''} onchange="${auto}"> 패키지 포함</label>
		<c:choose>
			<c:when test="${empty choices.packages()}"><p class="message">계산 기간에 판매하는 패키지가 없습니다.</p></c:when>
			<c:otherwise>
				<table class="table">
					<thead><tr><th>패키지</th><th>구분</th><th>판매 기간</th><th>금액(원)</th><th>구성</th><th>개수</th></tr></thead>
					<tbody>
					<c:forEach var="p" items="${choices.packages()}">
						<c:set var="field" value="pkg_${p.pack().id}"/>
						<tr>
							<td><c:out value="${p.pack().name}"/></td>
							<td>${p.pack().kindName}</td>
							<td>${p.schedule().startText} ~ ${p.schedule().endText}
								<span class="badge ${p.schedule().confirmed ? 'confirmed' : 'expected'}">${p.schedule().confirmed ? '확정' : '예상'}</span></td>
							<td>${p.pack().price}</td>
							<td><c:forEach var="cur" items="${setup.currencies}"><c:if test="${not empty p.pack().items[cur.id]}"><c:out value="${cur.name}"/>&#32;${p.pack().items[cur.id]}<br></c:if></c:forEach></td>
							<td><c:set var="packId" value="${p.pack().id}"/><input type="number" name="${field}" min="0" max="${empty p.pack().purchaseLimit ? 99 : p.pack().purchaseLimit}" class="short"
								value="${fn:escapeXml(not empty formError ? param[field] : input.packageQuantities[packId])}" placeholder="0">
								<c:if test="${not empty p.pack().purchaseLimit}"><span class="hint">최대 ${p.pack().purchaseLimit}</span></c:if></td>
						</tr>
					</c:forEach>
					</tbody>
				</table>
			</c:otherwise>
		</c:choose>
		<c:if test="${not empty choices.products()}">
			<table class="table">
				<thead><tr><th>오리지늄 판매 구간</th><th>금액(원)</th><th>얻는 재화</th><th>구매 횟수</th></tr></thead>
				<tbody>
				<c:forEach var="p" items="${choices.products()}">
					<c:set var="field" value="prd_${p.id}"/>
					<tr>
						<td><c:out value="${p.name}"/></td>
						<td>${p.price}</td>
						<td><c:forEach var="cur" items="${setup.currencies}"><c:if test="${cur.id == p.currencyId}"><c:out value="${cur.name}"/></c:if></c:forEach> ${p.amount}</td>
						<td><input type="number" name="${field}" min="0" max="99" class="short"
							value="${fn:escapeXml(not empty formError ? param[field] : input.productQuantities[p.id])}" placeholder="0"></td>
					</tr>
				</c:forEach>
				</tbody>
			</table>
		</c:if>
	</section>

	<section class="panel">
		<h2 class="section-title">획득 확률 <span class="hint">(목표를 고르지 않으면 계산하지 않습니다)</span></h2>
		<c:choose>
			<c:when test="${empty pickups}"><p class="message">이 배너는 픽업이나 규칙이 없어 확률을 계산할 수 없습니다.</p></c:when>
			<c:otherwise>
				<fieldset>
					<legend>목표 픽업 (여러 명이면 한 명이라도 얻을 확률)</legend>
					<c:forEach var="p" items="${pickups}">
						<label class="check"><input type="checkbox" name="target" value="${p.id}" ${input.targets.contains(p.id) ? 'checked' : ''}>
							<c:set var="ch" value="${p}"/><%@ include file="/WEB-INF/views/common/char-img.jspf" %><c:out value="${p.rarityName}"/>&#32;<c:out value="${p.name}"/></label>
					</c:forEach>
				</fieldset>
				<div class="form-grid">
					<label>지금 천장 횟수 (<c:out value="${pityRarity}"/> 없이 뽑은 횟수)
						<input type="number" name="miss" min="0" value="${input.missCount}"></label>
					<label>이 배너에서 이미 뽑은 횟수
						<input type="number" name="done" min="0" value="${input.pullCount}"></label>
				</div>
				<p class="hint">이 배너의 픽업은 아직 하나도 얻지 않은 것으로 계산합니다.</p>
			</c:otherwise>
		</c:choose>
		<button type="submit" class="button">계산</button>
	</section>
</form>

<c:if test="${not empty result}">
<section class="panel" id="result">
	<h2 class="section-title">결과</h2>
	<table class="table">
		<thead><tr><th>재화</th><th>보유</th><th>정기 수입</th><th>이벤트</th>
			<c:if test="${not empty result.paid()}"><th>패키지</th><th>오리지늄</th></c:if><th>합계</th></tr></thead>
		<tbody>
		<c:forEach var="line" items="${result.lines()}">
			<tr>
				<td><c:if test="${not empty line.imagePath()}"><img class="currency-img" src="${ctx}/image/view.do?path=${line.imagePath()}" alt="" onerror="this.remove()"> </c:if><c:out value="${line.currency().name}"/></td>
				<td>${line.owned()}</td><td>${line.income()}</td><td>${line.event()}</td>
				<c:if test="${not empty result.paid()}"><td>${line.pack()}</td><td>${line.product()}</td></c:if>
				<td><strong>${empty result.paid() ? line.free() : line.total()}</strong></td>
			</tr>
		</c:forEach>
		</tbody>
	</table>

	<c:if test="${!result.convertible()}"><p class="form-error">이 게임은 뽑기 비용이 등록되지 않아 뽑기 횟수로 바꿀 수 없습니다.</p></c:if>
	<c:if test="${not empty result.unconvertible()}">
		<p class="form-error">환산 비율이 없어 뽑기로 바꾸지 못한 재화: <c:forEach var="n" items="${result.unconvertible()}" varStatus="st"><c:out value="${n}"/>${st.last ? '' : ', '}</c:forEach></p>
	</c:if>

	<div class="compare">
		<div class="compare-box">
			<h3 class="sub-title">무과금</h3>
			<p class="big-result"><strong>${result.free().pulls()}회</strong></p>
			<p class="hint">남는 재화: <c:set var="left" value="0"/><c:forEach var="cur" items="${setup.currencies}"><c:if test="${result.free().remains()[cur.id] > 0}"><c:set var="left" value="${left + 1}"/><c:out value="${cur.name}"/>&#32;${result.free().remains()[cur.id]}&#32;</c:if></c:forEach>${left == 0 ? '없음' : ''}</p>
			<c:if test="${not empty result.free().percent()}"><p>목표 획득 확률 <strong>${result.free().percent()}%</strong></p></c:if>
		</div>
		<c:if test="${not empty result.paid()}">
			<div class="compare-box">
				<h3 class="sub-title">고른 상품 포함 <span class="hint">(${result.price()}원)</span></h3>
				<p class="big-result"><strong>${result.paid().pulls()}회</strong> <span class="hint">+${result.increase()}회</span></p>
				<p class="hint">남는 재화: <c:set var="left" value="0"/><c:forEach var="cur" items="${setup.currencies}"><c:if test="${result.paid().remains()[cur.id] > 0}"><c:set var="left" value="${left + 1}"/><c:out value="${cur.name}"/>&#32;${result.paid().remains()[cur.id]}&#32;</c:if></c:forEach>${left == 0 ? '없음' : ''}</p>
				<c:if test="${not empty result.paid().percent()}"><p>목표 획득 확률 <strong>${result.paid().percent()}%</strong></p></c:if>
			</div>
		</c:if>
	</div>
	<c:if test="${result.hasExpected()}"><p class="hint">예상 일정의 항목이 들어 있습니다. 한국 서버 사정에 따라 바뀔 수 있습니다.</p></c:if>

	<c:choose>
		<c:when test="${not empty sessionScope.loginMember}">
			<form method="post" action="${ctx}/planner/saveProcess.do" class="inline-form add-form">
				<input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
				<c:forEach var="entry" items="${input.parameters}">
					<c:forEach var="value" items="${entry.value}"><input type="hidden" name="${entry.key}" value="${fn:escapeXml(value)}"></c:forEach>
				</c:forEach>
				<input type="text" name="name" maxlength="100" placeholder="계획 이름 (선택)">
				<button type="submit" class="button">계획 저장</button>
			</form>
		</c:when>
		<c:otherwise>
			<p class="hint">계획을 저장하려면 <a href="${ctx}/member/login.do?next=${returnTo}">로그인</a>해 주세요.</p>
		</c:otherwise>
	</c:choose>
</section>
</c:if>
</c:if>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
