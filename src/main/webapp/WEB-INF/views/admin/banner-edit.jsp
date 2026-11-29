<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="csrf" value="${sessionScope.csrfToken}"/>

<c:url var="listUrl" value="/admin/banners"><c:param name="game" value="${form.gameId}"/></c:url>
<p class="back-link"><a href="${listUrl}">← 배너 관리</a></p>
<h1 class="page-title">${form['new'] ? '배너 등록' : '배너 수정'}</h1>

<c:if test="${not empty flash}">
	<section class="panel ${flashError ? 'form-error' : 'notice'}"><c:out value="${flash}"/></section>
</c:if>

<%-- 배너 정보와 서버별 일정 (F-43) --%>
<form method="post" action="${ctx}/admin/banners/edit" class="panel admin-form">
	<input type="hidden" name="_csrf" value="${csrf}">
	<input type="hidden" name="game" value="${form.gameId}">
	<c:if test="${!form['new']}"><input type="hidden" name="id" value="${form.id}"></c:if>

	<div class="form-grid">
		<label class="span-2">배너 이름
			<input type="text" name="name" maxlength="200" required value="${fn:escapeXml(form.name)}">
		</label>
		<label>배너 종류
			<select name="typeId" required>
				<option value="">고르세요</option>
				<c:forEach var="t" items="${types}">
					<option value="${t.id}" ${t.id == form.typeId ? 'selected' : ''}><c:out value="${t.name}"/></option>
				</c:forEach>
			</select>
		</label>
		<label>적용 규칙
			<select name="ruleId" required>
				<option value="">고르세요</option>
				<c:forEach var="r" items="${rules}">
					<option value="${r.id}" ${r.id == form.ruleId ? 'selected' : ''}><c:out value="${r.name}"/></option>
				</c:forEach>
			</select>
		</label>
		<label>상태
			<select name="status">
				<c:forEach var="st" items="${statuses}">
					<option value="${st}" ${st == form.status ? 'selected' : ''}><%@ include file="/WEB-INF/views/admin/status-label.jspf" %></option>
				</c:forEach>
			</select>
		</label>
		<label class="span-2">비고 <span class="hint">(복각, 신규 한정 등)</span>
			<input type="text" name="note" maxlength="1000" value="${fn:escapeXml(form.note)}">
		</label>
	</div>

	<h2 class="section-title">서버별 일정</h2>
	<p class="hint">입력한 서버 일정만 저장합니다. 비워 둔 서버의 일정은 지웁니다. 배너 ID는 가져온 데이터와 맞출 때 씁니다.</p>
	<table class="table">
		<thead><tr><th>서버</th><th>시작</th><th>종료</th><th>확정</th><th>배너 ID</th></tr></thead>
		<tbody>
		<c:forEach var="s" items="${form.schedules}">
			<tr>
				<td><c:out value="${s.serverName}"/><c:if test="${s.baseServer}"> <span class="hint">(기준)</span></c:if></td>
				<td><input type="datetime-local" name="s${s.serverId}_start" value="${fn:escapeXml(s.start)}"></td>
				<td><input type="datetime-local" name="s${s.serverId}_end" value="${fn:escapeXml(s.end)}"></td>
				<td><input type="checkbox" name="s${s.serverId}_confirmed" value="Y" ${s.confirmed ? 'checked' : ''} title="체크하지 않으면 예상 일정"></td>
				<td><input type="text" name="s${s.serverId}_external" maxlength="100" value="${fn:escapeXml(s.externalId)}"></td>
			</tr>
		</c:forEach>
		</tbody>
	</table>
	<button type="submit" class="button">저장</button>
	<c:if test="${!form['new']}">
		<c:url var="viewUrl" value="/banners/detail"><c:param name="id" value="${form.id}"/></c:url>
		<a class="button ghost" href="${viewUrl}">사용자 화면에서 보기</a>
		<span class="hint">공개 상태일 때만 보입니다.</span>
	</c:if>
</form>

<c:if test="${!form['new']}">
<datalist id="character-names">
	<c:forEach var="n" items="${characterNames}"><option value="${fn:escapeXml(n)}"></option></c:forEach>
</datalist>

<%-- 픽업 (F-44) --%>
<section class="panel" id="pickups">
	<h2 class="section-title">픽업 캐릭터 <span class="hint">(${fn:length(pickups)}명)</span></h2>
	<p class="hint">픽업 비율은 같은 등급 픽업끼리 픽업 몫을 나누는 비율입니다. 모두 같으면 똑같이 나눕니다.</p>
	<table class="table">
		<thead><tr><th>등급</th><th>이름</th><th>픽업 비율</th><th>순서</th><th></th></tr></thead>
		<tbody>
		<c:forEach var="p" items="${pickups}">
			<tr>
				<td><c:out value="${p.rarityName}"/></td>
				<td><c:out value="${p.name}"/><c:if test="${!p.released}"> <span class="tag-unreleased">한국 미출시</span></c:if></td>
				<td colspan="2">
					<form method="post" action="${ctx}/admin/banners/items" class="inline-form">
						<input type="hidden" name="_csrf" value="${csrf}">
						<input type="hidden" name="banner" value="${form.id}">
						<input type="hidden" name="character" value="${p.id}">
						<input type="number" name="weight" min="0.01" max="100" step="0.01" value="${p.weight}" class="short">
						<input type="number" name="order" step="1" value="${p.sortOrder}" class="short">
						<button type="submit" name="action" value="pickupUpdate" class="button ghost small">수정</button>
					</form>
				</td>
				<td>
					<form method="post" action="${ctx}/admin/banners/items" class="inline-form"
						onsubmit="return confirm('픽업에서 뺄까요?');">
						<input type="hidden" name="_csrf" value="${csrf}">
						<input type="hidden" name="banner" value="${form.id}">
						<input type="hidden" name="character" value="${p.id}">
						<button type="submit" name="action" value="pickupRemove" class="button ghost small">빼기</button>
					</form>
				</td>
			</tr>
		</c:forEach>
		</tbody>
	</table>
	<form method="post" action="${ctx}/admin/banners/items" class="inline-form add-form">
		<input type="hidden" name="_csrf" value="${csrf}">
		<input type="hidden" name="banner" value="${form.id}">
		<input type="text" name="name" list="character-names" placeholder="캐릭터 이름" required>
		<label>비율 <input type="number" name="weight" min="0.01" max="100" step="0.01" value="1" class="short"></label>
		<label>순서 <input type="number" name="order" step="1" value="${fn:length(pickups) + 1}" class="short"></label>
		<button type="submit" name="action" value="pickupAdd" class="button small">픽업 추가</button>
	</form>
</section>

<%-- 출현 목록 (F-61) --%>
<section class="panel" id="avail">
	<h2 class="section-title">출현 목록 <span class="hint">(${fn:length(avail)}명)</span></h2>
	<c:choose>
		<c:when test="${empty avail}">
			<p class="hint">출현 목록이 없어 배너 종류의 기본 출현 풀을 씁니다. 캐릭터를 넣거나 다른 배너의 목록을 복사하면 이 배너만의 목록을 씁니다.</p>
		</c:when>
		<c:otherwise>
			<p class="hint">이 배너는 아래 목록에서만 캐릭터가 나옵니다. 픽업 캐릭터는 목록에서 뺄 수 없습니다.</p>
		</c:otherwise>
	</c:choose>

	<div class="avail-tools">
		<form method="post" action="${ctx}/admin/banners/items" class="inline-form">
			<input type="hidden" name="_csrf" value="${csrf}">
			<input type="hidden" name="banner" value="${form.id}">
			<input type="text" name="name" list="character-names" placeholder="캐릭터 이름" required>
			<button type="submit" name="action" value="availAdd" class="button small">넣기</button>
		</form>
		<c:if test="${not empty copySources}">
			<form method="post" action="${ctx}/admin/banners/items" class="inline-form">
				<input type="hidden" name="_csrf" value="${csrf}">
				<input type="hidden" name="banner" value="${form.id}">
				<select name="from" required>
					<option value="">다른 배너의 목록</option>
					<c:forEach var="o" items="${copySources}">
						<option value="${o.id}"><c:out value="${o.name}"/></option>
					</c:forEach>
				</select>
				<button type="submit" name="action" value="availCopy" class="button small">복사해 오기</button>
			</form>
		</c:if>
		<c:if test="${not empty avail}">
			<form method="post" action="${ctx}/admin/banners/items" class="inline-form"
				onsubmit="return confirm('출현 목록을 모두 지울까요? 기본 출현 풀을 쓰게 됩니다.');">
				<input type="hidden" name="_csrf" value="${csrf}">
				<input type="hidden" name="banner" value="${form.id}">
				<button type="submit" name="action" value="availClear" class="button ghost small">모두 지우기</button>
			</form>
		</c:if>
	</div>

	<c:if test="${not empty avail}">
		<form method="post" action="${ctx}/admin/banners/items">
			<input type="hidden" name="_csrf" value="${csrf}">
			<input type="hidden" name="banner" value="${form.id}">
			<c:set var="prevRank" value="-1"/>
			<c:forEach var="ch" items="${avail}">
				<c:if test="${ch.rankNo != prevRank}">
					<c:if test="${prevRank != -1}"></ul></c:if>
					<h3 class="rarity-title rank-text rank-${ch.rankNo}"><c:out value="${ch.rarityName}"/></h3>
					<ul class="name-list check-list">
					<c:set var="prevRank" value="${ch.rankNo}"/>
				</c:if>
				<li><label><input type="checkbox" name="character" value="${ch.id}"> <c:out value="${ch.name}"/></label></li>
			</c:forEach>
			</ul>
			<p><button type="submit" name="action" value="availRemove" class="button ghost small">고른 캐릭터 빼기</button></p>
		</form>
	</c:if>
</section>
</c:if>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
