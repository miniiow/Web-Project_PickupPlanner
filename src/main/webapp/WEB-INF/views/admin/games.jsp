<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="csrf" value="${sessionScope.csrfToken}"/>
<c:set var="post" value="${ctx}/admin/games"/>

<h1 class="page-title">게임 설정</h1>

<c:if test="${not empty flash}">
	<section class="panel ${flashError ? 'form-error' : 'notice'}"><c:out value="${flash}"/></section>
</c:if>

<%-- F-41 게임 목록과 새 게임 --%>
<section class="panel">
	<h2 class="section-title">게임</h2>
	<table class="table">
		<thead><tr><th>코드</th><th>이름</th><th>사용</th><th></th></tr></thead>
		<tbody>
		<c:forEach var="g" items="${games}">
			<tr class="${g.id() == game.id() ? 'selected-row' : ''}">
				<td class="mono"><c:out value="${g.code()}"/></td>
				<td><a href="${ctx}/admin/games?id=${g.id()}"><c:out value="${g.name()}"/></a></td>
				<td>${g.active() ? '사용' : '사용 안 함'}</td>
				<td><a href="${ctx}/admin/games?id=${g.id()}">설정</a> · <a href="${ctx}/admin/rules?game=${g.id()}">규칙</a></td>
			</tr>
		</c:forEach>
		</tbody>
	</table>
	<form method="post" action="${post}" class="inline-form add-form">
		<input type="hidden" name="_csrf" value="${csrf}">
		<input type="hidden" name="action" value="game">
		<input type="text" name="code" maxlength="30" placeholder="코드 (예: starrail)" required>
		<input type="text" name="name" maxlength="100" placeholder="이름" required>
		<button type="submit" class="button small">게임 추가</button>
	</form>
	<p class="hint">새 게임은 등급, 재화, 서버, 배너 종류, 규칙을 데이터로 넣으면 프로그램을 고치지 않고 쓸 수 있습니다(C4).</p>
</section>

<c:if test="${not empty game}">
<c:set var="gid" value="${game.id()}"/>

<section class="panel" id="game">
	<h2 class="section-title"><c:out value="${game.name()}"/> 기본 정보</h2>
	<form method="post" action="${post}" class="inline-form add-form">
		<input type="hidden" name="_csrf" value="${csrf}">
		<input type="hidden" name="action" value="game">
		<input type="hidden" name="game" value="${gid}">
		<label>코드 <input type="text" name="code" maxlength="30" value="${fn:escapeXml(game.code())}" required></label>
		<label>이름 <input type="text" name="name" maxlength="100" value="${fn:escapeXml(game.name())}" required></label>
		<label><input type="checkbox" name="active" value="Y" ${game.active() ? 'checked' : ''}> 사용</label>
		<button type="submit" class="button small">저장</button>
	</form>
	<p class="hint">게임 코드는 가져오기 설정 파일 이름(/WEB-INF/import/코드.properties)으로도 씁니다.</p>
</section>

<%-- 서버 --%>
<section class="panel" id="server">
	<h2 class="section-title">서버</h2>
	<p class="hint">기준 서버는 한 곳입니다(명일방주는 한국). 일정과 확정·예상 구분은 기준 서버를 따릅니다.</p>
	<table class="table setting-table">
		<thead><tr><th>코드</th><th>이름</th><th>기준</th><th></th></tr></thead>
		<tbody>
		<c:forEach var="s" items="${servers}">
			<c:set var="f" value="srv${s.id()}"/>
			<tr>
				<td><input form="${f}" type="text" name="code" maxlength="10" value="${fn:escapeXml(s.code())}" class="short" required></td>
				<td><input form="${f}" type="text" name="name" maxlength="50" value="${fn:escapeXml(s.name())}" required></td>
				<td><input form="${f}" type="checkbox" name="base" value="Y" ${s.base() ? 'checked' : ''}></td>
				<td><form id="${f}" method="post" action="${post}" class="inline-form">
					<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${gid}">
					<input type="hidden" name="section" value="server"><input type="hidden" name="id" value="${s.id()}">
					<button type="submit" name="action" value="save" class="button ghost small">저장</button>
					<button type="submit" name="action" value="delete" class="button ghost small" onclick="return confirm('지울까요?');">지우기</button>
				</form></td>
			</tr>
		</c:forEach>
		<tr class="new-row">
			<td><input form="srvNew" type="text" name="code" maxlength="10" class="short" placeholder="JP" required></td>
			<td><input form="srvNew" type="text" name="name" maxlength="50" placeholder="일본 서버" required></td>
			<td><input form="srvNew" type="checkbox" name="base" value="Y"></td>
			<td><form id="srvNew" method="post" action="${post}" class="inline-form">
				<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${gid}">
				<input type="hidden" name="section" value="server">
				<button type="submit" name="action" value="save" class="button small">추가</button>
			</form></td>
		</tr>
		</tbody>
	</table>
</section>

<%-- 등급 --%>
<section class="panel" id="rarity">
	<h2 class="section-title">등급</h2>
	<p class="hint">순서(rank)가 클수록 높은 등급입니다. 최고 등급은 한 개만 고릅니다.</p>
	<c:if test="${not empty rarityWarning}"><p class="form-error"><c:out value="${rarityWarning}"/></p></c:if>
	<table class="table setting-table">
		<thead><tr><th>코드</th><th>이름</th><th>순서</th><th>최고</th><th></th></tr></thead>
		<tbody>
		<c:forEach var="r" items="${rarities}">
			<c:set var="f" value="rar${r.id()}"/>
			<tr>
				<td><input form="${f}" type="text" name="code" maxlength="20" value="${fn:escapeXml(r.code())}" class="short" required></td>
				<td><input form="${f}" type="text" name="name" maxlength="30" value="${fn:escapeXml(r.name())}" class="short" required></td>
				<td><input form="${f}" type="number" name="rankNo" min="0" max="100" value="${r.rankNo()}" class="short" required></td>
				<td><input form="${f}" type="checkbox" name="top" value="Y" ${r.top() ? 'checked' : ''}></td>
				<td><form id="${f}" method="post" action="${post}" class="inline-form">
					<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${gid}">
					<input type="hidden" name="section" value="rarity"><input type="hidden" name="id" value="${r.id()}">
					<button type="submit" name="action" value="save" class="button ghost small">저장</button>
					<button type="submit" name="action" value="delete" class="button ghost small" onclick="return confirm('지울까요?');">지우기</button>
				</form></td>
			</tr>
		</c:forEach>
		<tr class="new-row">
			<td><input form="rarNew" type="text" name="code" maxlength="20" class="short" placeholder="R2" required></td>
			<td><input form="rarNew" type="text" name="name" maxlength="30" class="short" placeholder="2성" required></td>
			<td><input form="rarNew" type="number" name="rankNo" min="0" max="100" class="short" required></td>
			<td><input form="rarNew" type="checkbox" name="top" value="Y"></td>
			<td><form id="rarNew" method="post" action="${post}" class="inline-form">
				<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${gid}">
				<input type="hidden" name="section" value="rarity">
				<button type="submit" name="action" value="save" class="button small">추가</button>
			</form></td>
		</tr>
		</tbody>
	</table>
</section>

<%-- 재화 --%>
<section class="panel" id="currency">
	<h2 class="section-title">재화</h2>
	<p class="hint">외부 ID는 게임 계정 연동에서 재화를 맞출 때 씁니다. 순서는 화면에 보이는 순서입니다.</p>
	<table class="table setting-table">
		<thead><tr><th>코드</th><th>이름</th><th>외부 ID</th><th>순서</th><th>사용</th><th></th></tr></thead>
		<tbody>
		<c:forEach var="c" items="${currencies}">
			<c:set var="f" value="cur${c.id()}"/>
			<tr>
				<td><input form="${f}" type="text" name="code" maxlength="30" value="${fn:escapeXml(c.code())}" class="short" required></td>
				<td><input form="${f}" type="text" name="name" maxlength="50" value="${fn:escapeXml(c.name())}" required></td>
				<td><input form="${f}" type="text" name="externalId" maxlength="100" value="${fn:escapeXml(c.externalId())}" class="short"></td>
				<td><input form="${f}" type="number" name="sortOrder" value="${c.sortOrder()}" class="short"></td>
				<td><input form="${f}" type="checkbox" name="active" value="Y" ${c.active() ? 'checked' : ''}></td>
				<td><form id="${f}" method="post" action="${post}" class="inline-form">
					<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${gid}">
					<input type="hidden" name="section" value="currency"><input type="hidden" name="id" value="${c.id()}">
					<button type="submit" name="action" value="save" class="button ghost small">저장</button>
					<button type="submit" name="action" value="delete" class="button ghost small" onclick="return confirm('지울까요?');">지우기</button>
				</form></td>
			</tr>
		</c:forEach>
		<tr class="new-row">
			<td><input form="curNew" type="text" name="code" maxlength="30" class="short" required></td>
			<td><input form="curNew" type="text" name="name" maxlength="50" required></td>
			<td><input form="curNew" type="text" name="externalId" maxlength="100" class="short"></td>
			<td><input form="curNew" type="number" name="sortOrder" class="short" value="${fn:length(currencies) + 1}"></td>
			<td></td>
			<td><form id="curNew" method="post" action="${post}" class="inline-form">
				<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${gid}">
				<input type="hidden" name="section" value="currency">
				<button type="submit" name="action" value="save" class="button small">추가</button>
			</form></td>
		</tr>
		</tbody>
	</table>
</section>

<%-- 환산 비율 --%>
<section class="panel" id="exchange">
	<h2 class="section-title">재화 환산 비율</h2>
	<p class="hint">왼쪽 재화를 오른쪽 재화로 바꾸는 비율입니다. 예: 오리지늄 1 → 합성옥 180</p>
	<table class="table setting-table">
		<thead><tr><th>바꿀 재화</th><th>수량</th><th>받는 재화</th><th>수량</th><th></th></tr></thead>
		<tbody>
		<c:forEach var="x" items="${exchanges}">
			<c:set var="f" value="exc${x.id()}"/>
			<tr>
				<td><select form="${f}" name="fromId"><c:forEach var="c" items="${currencies}"><option value="${c.id()}" ${c.id() == x.fromId() ? 'selected' : ''}><c:out value="${c.name()}"/></option></c:forEach></select></td>
				<td><input form="${f}" type="number" name="fromAmount" min="1" value="${x.fromAmount()}" class="short" required></td>
				<td><select form="${f}" name="toId"><c:forEach var="c" items="${currencies}"><option value="${c.id()}" ${c.id() == x.toId() ? 'selected' : ''}><c:out value="${c.name()}"/></option></c:forEach></select></td>
				<td><input form="${f}" type="number" name="toAmount" min="1" value="${x.toAmount()}" class="short" required></td>
				<td><form id="${f}" method="post" action="${post}" class="inline-form">
					<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${gid}">
					<input type="hidden" name="section" value="exchange"><input type="hidden" name="id" value="${x.id()}">
					<button type="submit" name="action" value="save" class="button ghost small">저장</button>
					<button type="submit" name="action" value="delete" class="button ghost small" onclick="return confirm('지울까요?');">지우기</button>
				</form></td>
			</tr>
		</c:forEach>
		<tr class="new-row">
			<td><select form="excNew" name="fromId"><c:forEach var="c" items="${currencies}"><option value="${c.id()}"><c:out value="${c.name()}"/></option></c:forEach></select></td>
			<td><input form="excNew" type="number" name="fromAmount" min="1" value="1" class="short" required></td>
			<td><select form="excNew" name="toId"><c:forEach var="c" items="${currencies}"><option value="${c.id()}"><c:out value="${c.name()}"/></option></c:forEach></select></td>
			<td><input form="excNew" type="number" name="toAmount" min="1" class="short" required></td>
			<td><form id="excNew" method="post" action="${post}" class="inline-form">
				<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${gid}">
				<input type="hidden" name="section" value="exchange">
				<button type="submit" name="action" value="save" class="button small">추가</button>
			</form></td>
		</tr>
		</tbody>
	</table>
</section>

<%-- 뽑기 비용 --%>
<section class="panel" id="cost">
	<h2 class="section-title">뽑기 1회 비용</h2>
	<p class="hint">내 재화로 뽑기(F-14)는 1회 비용이 작은 재화부터 씁니다.</p>
	<table class="table setting-table">
		<thead><tr><th>재화</th><th>1회 비용</th><th></th></tr></thead>
		<tbody>
		<c:forEach var="p" items="${costs}">
			<c:set var="f" value="cost${p.id()}"/>
			<tr>
				<td><select form="${f}" name="currencyId"><c:forEach var="c" items="${currencies}"><option value="${c.id()}" ${c.id() == p.currencyId() ? 'selected' : ''}><c:out value="${c.name()}"/></option></c:forEach></select></td>
				<td><input form="${f}" type="number" name="cost" min="1" value="${p.costPerPull()}" class="short" required></td>
				<td><form id="${f}" method="post" action="${post}" class="inline-form">
					<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${gid}">
					<input type="hidden" name="section" value="cost"><input type="hidden" name="id" value="${p.id()}">
					<button type="submit" name="action" value="save" class="button ghost small">저장</button>
					<button type="submit" name="action" value="delete" class="button ghost small" onclick="return confirm('지울까요?');">지우기</button>
				</form></td>
			</tr>
		</c:forEach>
		<tr class="new-row">
			<td><select form="costNew" name="currencyId"><c:forEach var="c" items="${currencies}"><option value="${c.id()}"><c:out value="${c.name()}"/></option></c:forEach></select></td>
			<td><input form="costNew" type="number" name="cost" min="1" class="short" required></td>
			<td><form id="costNew" method="post" action="${post}" class="inline-form">
				<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${gid}">
				<input type="hidden" name="section" value="cost">
				<button type="submit" name="action" value="save" class="button small">추가</button>
			</form></td>
		</tr>
		</tbody>
	</table>
</section>

<%-- 배너 종류 --%>
<section class="panel" id="type">
	<h2 class="section-title">배너 종류</h2>
	<p class="hint">기본 규칙은 가져온 새 배너에 붙는 규칙입니다. 비어 있으면 그 종류의 새 배너는 반영되지 않습니다.
		선행 일수는 다른 서버 일정에 더해 기준 서버 예상 일정을 만드는 일수이고, 비우면 예상 일정을 만들지 않습니다.</p>
	<datalist id="pool-codes"><c:forEach var="pc" items="${poolCodes}"><option value="${fn:escapeXml(pc)}"></option></c:forEach></datalist>
	<table class="table setting-table">
		<thead><tr><th>코드</th><th>이름</th><th>기본 규칙</th><th>출현 풀</th><th>선행 일수</th><th></th></tr></thead>
		<tbody>
		<c:forEach var="t" items="${types}">
			<c:set var="f" value="type${t.id()}"/>
			<tr class="${t.defaultRuleId() == null ? 'warn-row' : ''}">
				<td><input form="${f}" type="text" name="code" maxlength="30" value="${fn:escapeXml(t.code())}" class="short" required></td>
				<td><input form="${f}" type="text" name="name" maxlength="50" value="${fn:escapeXml(t.name())}" class="short" required></td>
				<td><select form="${f}" name="defaultRuleId"><option value="">(없음)</option><c:forEach var="r" items="${rules}"><option value="${r.id}" ${r.id == t.defaultRuleId() ? 'selected' : ''}><c:out value="${r.name}"/></option></c:forEach></select></td>
				<td><input form="${f}" type="text" name="poolCode" maxlength="20" list="pool-codes" value="${fn:escapeXml(t.poolCode())}" class="short" required></td>
				<td><input form="${f}" type="number" name="leadDays" min="0" max="3650" value="${t.leadDays()}" class="short"></td>
				<td><form id="${f}" method="post" action="${post}" class="inline-form">
					<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${gid}">
					<input type="hidden" name="section" value="type"><input type="hidden" name="id" value="${t.id()}">
					<button type="submit" name="action" value="save" class="button ghost small">저장</button>
					<button type="submit" name="action" value="delete" class="button ghost small" onclick="return confirm('지울까요?');">지우기</button>
				</form></td>
			</tr>
		</c:forEach>
		<tr class="new-row">
			<td><input form="typeNew" type="text" name="code" maxlength="30" class="short" required></td>
			<td><input form="typeNew" type="text" name="name" maxlength="50" class="short" required></td>
			<td><select form="typeNew" name="defaultRuleId"><option value="">(없음)</option><c:forEach var="r" items="${rules}"><option value="${r.id}"><c:out value="${r.name}"/></option></c:forEach></select></td>
			<td><input form="typeNew" type="text" name="poolCode" maxlength="20" list="pool-codes" class="short" required></td>
			<td><input form="typeNew" type="number" name="leadDays" min="0" max="3650" class="short"></td>
			<td><form id="typeNew" method="post" action="${post}" class="inline-form">
				<input type="hidden" name="_csrf" value="${csrf}"><input type="hidden" name="game" value="${gid}">
				<input type="hidden" name="section" value="type">
				<button type="submit" name="action" value="save" class="button small">추가</button>
			</form></td>
		</tr>
		</tbody>
	</table>
</section>
</c:if>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
