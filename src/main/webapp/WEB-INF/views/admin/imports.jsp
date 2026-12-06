<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="csrf" value="${sessionScope.csrfToken}"/>

<h1 class="page-title">데이터 가져오기</h1>

<c:if test="${not empty flash}">
	<section class="panel multiline ${flashError ? 'form-error' : 'notice'}"><c:out value="${flash}"/></section>
</c:if>

<c:choose>
<c:when test="${empty games}">
	<section class="panel message"><p>등록된 게임이 없습니다.</p></section>
</c:when>
<c:otherwise>

<form class="panel search-form" method="get" action="${ctx}/admin/import/list.do">
	<div class="field">
		<label for="game">게임</label>
		<select id="game" name="game" onchange="this.form.submit()">
			<c:forEach var="g" items="${games}">
				<option value="${g.id}" ${g.id == game.id ? 'selected' : ''}><c:out value="${g.name}"/></option>
			</c:forEach>
		</select>
	</div>
</form>

<%-- 가져오기 실행 (F-51 자동, F-50 파일) --%>
<section class="panel">
	<h2 class="section-title">가져오기 실행</h2>
	<p class="hint">공개 게임 데이터에서 배너·캐릭터·이벤트 일정을 읽어, 지금 DB와 다른 것만 아래 확인 목록에 넣습니다. 반영하기 전에는 사용자 화면에 나타나지 않습니다.
		이벤트 파일(약 20MB씩)은 매번 받고 캐릭터 표는 모르는 캐릭터가 있을 때만 받으므로 시간이 걸릴 수 있습니다.</p>
	<form method="post" action="${ctx}/admin/import/run.do" enctype="multipart/form-data" class="stack-form"
		onsubmit="this.querySelector('button').disabled=true; this.querySelector('button').textContent='가져오는 중…';">
		<input type="hidden" name="_csrf" value="${csrf}">
		<input type="hidden" name="game" value="${game.id}">
		<details>
			<summary>자동으로 받지 못할 때: 파일 직접 올리기 (F-50)</summary>
			<p class="hint">올린 파일은 그 파일을 쓰고, 올리지 않은 것은 설정의 주소에서 받습니다.</p>
			<c:forEach var="k" items="${fileKeys}">
				<label><c:out value="${k}"/> <input type="file" name="${k}" accept=".json,application/json"></label>
			</c:forEach>
		</details>
		<div><button type="submit" class="button">가져오기</button></div>
	</form>

	<c:if test="${not empty batches}">
		<h3 class="sub-title">최근 실행</h3>
		<table class="table">
			<thead><tr><th>일시</th><th>방식</th><th>결과</th><th>내용</th><th>실행</th></tr></thead>
			<tbody>
			<c:forEach var="b" items="${batches}">
				<tr>
					<td>${fn:replace(fn:substring(b.executedAt, 0, 16), 'T', ' ')}</td>
					<td>${b.source == 'AUTO' ? '자동' : '파일'}</td>
					<td><span class="badge ${b.result == 'SUCCESS' ? 'confirmed' : 'expected'}">${b.result == 'SUCCESS' ? '성공' : '실패'}</span></td>
					<td><c:out value="${b.message}"/></td>
					<td><c:out value="${b.executedBy}"/></td>
				</tr>
			</c:forEach>
			</tbody>
		</table>
	</c:if>
</section>

<%-- 확인 대기 목록 (F-52) 과 반영·제외 (F-53) --%>
<section class="panel">
	<h2 class="section-title">확인 대기 <span class="hint">(캐릭터 ${fn:length(characterItems)}건, 배너 ${fn:length(bannerItems)}건, 이벤트 ${fn:length(eventItems)}건)</span></h2>
	<c:choose>
	<c:when test="${empty characterItems and empty bannerItems and empty eventItems}">
		<p class="message">확인할 내용이 없습니다.</p>
	</c:when>
	<c:otherwise>
	<p class="hint">반영하면 캐릭터를 먼저 넣고 배너를 넣습니다. 새 배너는 픽업이 있으면 바로 공개하고, 없으면 확인 대기(PENDING)로 만듭니다.
		중국 서버 배너는 배너 종류에 정한 일수만큼 뒤로 미룬 한국 예상 일정도 만듭니다(표준은 만들지 않음).</p>
	<form method="post" action="${ctx}/admin/import/apply.do" id="items-form">
		<input type="hidden" name="_csrf" value="${csrf}">
		<input type="hidden" name="game" value="${game.id}">
		<div class="avail-tools">
			<button type="submit" class="button small">고른 항목 반영</button>
			<button type="submit" formaction="${ctx}/admin/import/exclude.do" class="button ghost small">고른 항목 제외</button>
			<button type="submit" name="all" value="Y" class="button small"
				onclick="return confirm('확인 대기 항목을 모두 반영할까요?');">모두 반영</button>
			<button type="submit" name="all" value="Y" formaction="${ctx}/admin/import/exclude.do" class="button ghost small"
				onclick="return confirm('확인 대기 항목을 모두 제외할까요?');">모두 제외</button>
			<label class="hint"><input type="checkbox" onclick="document.querySelectorAll('#items-form input[name=item]').forEach(c => c.checked = this.checked)"> 모두 고르기</label>
		</div>

		<c:if test="${not empty characterItems}">
			<h3 class="sub-title">캐릭터</h3>
			<table class="table">
				<thead><tr><th></th><th>구분</th><th>ID</th><th>이름</th><th>등급</th><th>한국 출시</th><th>이전</th></tr></thead>
				<tbody>
				<c:forEach var="it" items="${characterItems}">
					<tr>
						<td><input type="checkbox" name="item" value="${it.id}"></td>
						<td><span class="badge ${it.newItem ? 'type' : 'expected'}">${it.newItem ? '새로' : '바뀜'}</span></td>
						<td class="mono"><c:out value="${it.externalId}"/></td>
						<td><c:out value="${it.name}"/></td>
						<td>${it.rank}성</td>
						<td>${it.released ? '출시' : '미출시'}</td>
						<td><c:out value="${it.previous}"/></td>
					</tr>
				</c:forEach>
				</tbody>
			</table>
		</c:if>

		<c:if test="${not empty bannerItems}">
			<h3 class="sub-title">배너</h3>
			<table class="table">
				<thead><tr><th></th><th>구분</th><th>서버</th><th>종류</th><th>이름</th><th>일정</th><th>픽업</th><th>출현</th><th>짝</th></tr></thead>
				<tbody>
				<c:forEach var="it" items="${bannerItems}">
					<tr>
						<td><input type="checkbox" name="item" value="${it.id}"></td>
						<td><span class="badge ${it.newItem ? 'type' : 'expected'}">${it.newItem ? '새로' : '바뀜'}</span></td>
						<td>${it.serverCode}</td>
						<td><c:out value="${it.typeCode}"/></td>
						<td><c:out value="${it.name}"/><div class="hint mono"><c:out value="${it.externalId}"/></div>
							<c:if test="${not empty it.previous}"><div class="hint">이전: <c:out value="${it.previous}"/></div></c:if></td>
						<td>${it.period}</td>
						<td><c:out value="${empty it.pickupSummary ? '-' : it.pickupSummary}"/></td>
						<td>${it.availCount > 0 ? it.availCount : '-'}<c:if test="${not empty it.detailSource}"> <span class="hint">(${it.detailSource})</span></c:if></td>
						<td class="hint mono"><c:out value="${it.pair}"/></td>
					</tr>
				</c:forEach>
				</tbody>
			</table>
		</c:if>

		<c:if test="${not empty eventItems}">
			<h3 class="sub-title">이벤트</h3>
			<p class="hint">새 이벤트는 확인 대기(PENDING)로 만들어지므로 이벤트 관리에서 보상을 넣고 사용으로 바꿔야 재화 플래너에 나옵니다.</p>
			<table class="table">
				<thead><tr><th></th><th>구분</th><th>서버</th><th>이름</th><th>일정</th><th>한국 예상 일정</th></tr></thead>
				<tbody>
				<c:forEach var="it" items="${eventItems}">
					<tr>
						<td><input type="checkbox" name="item" value="${it.id}"></td>
						<td><span class="badge ${it.newItem ? 'type' : 'expected'}">${it.newItem ? '새로' : '바뀜'}</span></td>
						<td>${it.serverCode}</td>
						<td><c:out value="${it.name}"/><div class="hint mono"><c:out value="${it.externalId}"/></div>
							<c:if test="${not empty it.previous}"><div class="hint">이전: <c:out value="${it.previous}"/></div></c:if></td>
						<td>${it.period}</td>
						<td>${empty it.expected ? '-' : it.expected}</td>
					</tr>
				</c:forEach>
				</tbody>
			</table>
		</c:if>
	</form>
	</c:otherwise>
	</c:choose>
	<p class="hint">픽업과 출현 목록은 PRTS(prts.wiki)의 데이터를 바탕으로 하며 CC BY-NC-SA 조건을 따릅니다.</p>
</section>

</c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
