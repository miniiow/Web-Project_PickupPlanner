<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="csrf" value="${sessionScope.csrfToken}"/>

<p class="back-link"><a href="${ctx}/admin/rule/list.do?game=${form.gameId}">← 규칙 관리</a></p>
<h1 class="page-title">${form['new'] ? '규칙 등록' : '규칙 수정'}</h1>

<c:if test="${not empty flash}">
	<section class="panel ${flashError ? 'form-error' : 'notice'}"><c:out value="${flash}"/></section>
</c:if>

<form method="post" action="${ctx}/admin/rule/save.do" class="panel admin-form">
	<input type="hidden" name="_csrf" value="${csrf}">
	<input type="hidden" name="game" value="${form.gameId}">
	<c:if test="${!form['new']}"><input type="hidden" name="id" value="${form.id}"></c:if>

	<div class="form-grid">
		<label class="span-2">규칙 이름
			<input type="text" name="name" maxlength="100" required value="${fn:escapeXml(form.name)}">
		</label>
		<label>상태
			<span><input type="checkbox" name="active" value="Y" ${form.active ? 'checked' : ''}> 사용</span>
		</label>
		<label class="span-3">설명 <span class="hint">(인게임 확률 안내 요약)</span>
			<input type="text" name="description" maxlength="1000" value="${fn:escapeXml(form.description)}">
		</label>
	</div>

	<h2 class="section-title">천장 (F-10, F-11)</h2>
	<div class="form-grid">
		<label>천장 범위
			<select name="pityScope">
				<option value="GROUP" ${form.pityScope == 'GROUP' ? 'selected' : ''}>묶음 공유 (같은 묶음 배너끼리 이어짐)</option>
				<option value="BANNER" ${form.pityScope == 'BANNER' ? 'selected' : ''}>배너별 (배너마다 따로)</option>
			</select>
		</label>
		<label>천장 묶음 <span class="hint">(묶음 공유일 때)</span>
			<select name="pityGroupId">
				<option value="">새 묶음 만들기</option>
				<c:forEach var="g" items="${groups}">
					<option value="${g.id()}" ${g.id() == form.pityGroupId ? 'selected' : ''}><c:out value="${g.name()}"/> (<c:out value="${g.code()}"/>)</option>
				</c:forEach>
			</select>
		</label>
		<label>새 묶음 코드·이름
			<span class="pair-inputs">
				<input type="text" name="newGroupCode" maxlength="30" placeholder="limited" value="${fn:escapeXml(form.newGroupCode)}">
				<input type="text" name="newGroupName" maxlength="50" placeholder="한정 헤드헌팅" value="${fn:escapeXml(form.newGroupName)}">
			</span>
		</label>
		<label>천장 등급
			<select name="pityRarityId">
				<c:forEach var="r" items="${rarities}">
					<option value="${r.id()}" ${r.id() == form.pityRarityId ? 'selected' : ''}><c:out value="${r.name()}"/></option>
				</c:forEach>
			</select>
		</label>
		<label>천장 시작 횟수 <span class="hint">(이만큼 연속으로 못 뽑으면 다음부터 오름)</span>
			<input type="number" name="pityStartCount" min="0" step="1" required value="${fn:escapeXml(form.pityStartCount)}">
		</label>
		<label>1회마다 오르는 확률(%)
			<input type="number" name="pityStepRate" min="0" max="100" step="0.01" required value="${fn:escapeXml(form.pityStepRate)}">
		</label>
	</div>

	<h2 class="section-title">등급별 확률과 픽업 몫 <span class="hint">(확률 합 100%)</span></h2>
	<p class="hint">픽업 몫은 그 등급 확률 중 픽업 캐릭터들이 나누는 비율입니다(예: 표준 6성 50%). 픽업 사이의 나눔은 배너의 픽업 비율을 따릅니다.</p>
	<table class="table">
		<thead><tr><th>등급</th><th>확률(%)</th><th>픽업 몫(%)</th></tr></thead>
		<tbody>
		<c:forEach var="line" items="${form.rates}">
			<tr>
				<td class="rank-text rank-${line.rankNo}"><c:out value="${line.rarityName}"/></td>
				<td><input type="number" name="base_${line.rarityId}" min="0" max="100" step="0.01" class="short" value="${fn:escapeXml(line.baseRate)}"></td>
				<td><input type="number" name="share_${line.rarityId}" min="0" max="100" step="0.01" class="short" value="${fn:escapeXml(line.shareRate)}"></td>
			</tr>
		</c:forEach>
		</tbody>
	</table>

	<h2 class="section-title">보장</h2>
	<ul class="hint kind-help">
		<li><b>PICKUP_ONCE</b>: 기준 횟수째 뽑기까지 대상 등급 픽업을 못 얻었으면 그 뽑기에서 픽업 확정(배너당 1회). "앞선 보장과 다른 캐릭터"를 고르면 아직 못 얻은 픽업 중에서 나옵니다.</li>
		<li><b>TARGET_REPEAT</b>: 대상 등급 픽업을 마지막으로 얻은 뒤 기준 횟수째 뽑기에서 픽업 확정. 얻으면 다시 셉니다.</li>
		<li><b>RARITY_BY</b>: 처음 기준 횟수 안에 대상 등급 픽업을 못 얻었으면, 그 뒤 처음 나오는 대상 등급은 픽업(1회).</li>
		<li><b>BONUS_ONCE</b>: 기준 횟수째 뽑기를 하면 대상 등급의 첫 번째 픽업(픽업 순서가 가장 앞)을 하나 더 지급(1회). 천장에는 영향이 없습니다.</li>
	</ul>
	<input type="hidden" name="gcount" value="${fn:length(form.guarantees)}">
	<table class="table">
		<thead><tr><th>순서</th><th>종류</th><th>기준 횟수</th><th>대상 등급</th><th>다른 캐릭터</th><th>설명</th><th>빼기</th></tr></thead>
		<tbody>
		<c:forEach var="g" items="${form.guarantees}" varStatus="st">
			<c:set var="i" value="${st.index}"/>
			<tr class="${g.blank ? 'new-row' : ''}">
				<td>${st.count}</td>
				<td><select name="g${i}_kind">
					<option value="">${g.blank ? '(새 보장)' : '고르세요'}</option>
					<c:forEach var="k" items="${kinds}"><option value="${k}" ${k == g.kind ? 'selected' : ''}>${k}</option></c:forEach>
				</select></td>
				<td><input type="number" name="g${i}_trigger" min="1" step="1" class="short" value="${fn:escapeXml(g.triggerCount)}"></td>
				<td><select name="g${i}_rarity">
					<c:forEach var="r" items="${rarities}"><option value="${r.id()}" ${r.id() == g.rarityId ? 'selected' : ''}><c:out value="${r.name()}"/></option></c:forEach>
				</select></td>
				<td><input type="checkbox" name="g${i}_distinct" value="Y" ${g.distinct ? 'checked' : ''}></td>
				<td><input type="text" name="g${i}_desc" maxlength="500" value="${fn:escapeXml(g.description)}"></td>
				<td><c:if test="${!g.blank}"><input type="checkbox" name="g${i}_remove" value="Y"></c:if></td>
			</tr>
		</c:forEach>
		</tbody>
	</table>
	<p class="hint">보장을 더 넣으려면 저장한 뒤 다시 빈 줄에 입력합니다. 저장하면 순서대로 다시 번호를 매깁니다.</p>

	<button type="submit" class="button">저장</button>
</form>

<c:if test="${!form['new']}">
	<form method="post" action="${ctx}/admin/rule/delete.do" class="panel inline-form"
		onsubmit="return confirm('이 규칙을 지울까요? 배너나 배너 종류가 쓰고 있으면 지워지지 않습니다.');">
		<input type="hidden" name="_csrf" value="${csrf}">
		<input type="hidden" name="game" value="${form.gameId}">
		<input type="hidden" name="id" value="${form.id}">
		<button type="submit" class="button ghost small">규칙 지우기</button>
		<span class="hint">쓰는 배너가 있으면 지우지 말고 "사용"을 끄세요.</span>
	</form>
</c:if>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
