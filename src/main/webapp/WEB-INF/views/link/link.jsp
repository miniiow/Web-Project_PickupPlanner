<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:choose>
	<c:when test="${fromProbability}"><c:url var="backUrl" value="/probability/form.do"><c:if test="${not empty bannerId}"><c:param name="banner" value="${bannerId}"/></c:if></c:url></c:when>
	<c:when test="${not empty bannerId}"><c:url var="backUrl" value="/gacha/simulator.do"><c:param name="banner" value="${bannerId}"/></c:url></c:when>
	<c:otherwise><c:url var="backUrl" value="/banner/list.do"><c:param name="game" value="${game.id}"/></c:url></c:otherwise>
</c:choose>
<p class="back-link"><a href="${backUrl}">← 돌아가기 (재화 직접 입력)</a></p>

<h1 class="page-title">게임 계정 연동 <span class="badge expected">실험적</span></h1>

<c:if test="${not empty linkMessage}">
	<section class="panel ${linkError ? 'form-error' : 'notice'}"><c:out value="${linkMessage}"/></section>
</c:if>

<%-- F-55 비공식 연동 경고 --%>
<section class="panel warning-box">
	<h2 class="section-title">먼저 읽어 주세요</h2>
	<ul>
		<li>계정 연동은 게임 회사가 <strong>공식으로 제공하는 방법이 아닙니다.</strong> 약관 위반으로 볼 수 있고, 계정 제재를 받을 수 있습니다.</li>
		<li>게임이 업데이트되면 <strong>갑자기 작동하지 않을 수 있는 실험적 기능</strong>입니다.</li>
		<li>입력한 이메일과 인증 코드는 재화를 가져오는 동안에만 쓰고 저장하지 않습니다. 가져오는 것은 보유 재화(오리지늄, 합성옥, 헤드헌팅권)뿐입니다.</li>
		<li>연동하지 않아도 재화를 직접 입력해서 모든 기능을 쓸 수 있습니다(F-57).</li>
	</ul>
	<c:if test="${!consented}">
		<form method="post" action="${ctx}/link/consent.do" class="inline-form">
			<c:if test="${not empty bannerId}"><input type="hidden" name="banner" value="${bannerId}"></c:if>
			<input type="hidden" name="game" value="${game.id}">
				<c:if test="${fromProbability}"><input type="hidden" name="from" value="probability"></c:if>
			<label><input type="checkbox" name="agree" value="Y" required> 위 내용을 확인했고 위험을 이해합니다.</label>
			<button type="submit" class="button small">확인</button>
		</form>
	</c:if>
</section>

<c:if test="${consented}">
	<c:choose>
	<c:when test="${!available}">
		<section class="panel message"><p><c:out value="${game.name}"/>은(는) 계정 연동 방법이 없습니다. 재화를 직접 입력해 주세요.</p></section>
	</c:when>
	<c:otherwise>
		<section class="panel">
			<h2 class="section-title">1. 인증 코드 받기</h2>
			<p class="hint">게임 계정(Yostar)에 연결된 이메일로 인증 코드를 보냅니다.</p>
			<form method="post" action="${ctx}/link/sendCode.do" class="inline-form add-form">
				<c:if test="${not empty bannerId}"><input type="hidden" name="banner" value="${bannerId}"></c:if>
				<input type="hidden" name="game" value="${game.id}">
				<c:if test="${fromProbability}"><input type="hidden" name="from" value="probability"></c:if>
				<input type="email" name="email" maxlength="254" placeholder="게임 계정 이메일" autocomplete="email" required value="${fn:escapeXml(codeSentTo)}">
				<button type="submit" class="button small">인증 코드 보내기</button>
			</form>
		</section>

		<c:if test="${not empty codeSentTo}">
			<section class="panel">
				<h2 class="section-title">2. 인증 코드 입력</h2>
				<p class="hint"><c:out value="${codeSentTo}"/>로 받은 코드를 입력하면 보유 재화를 가져와 시뮬레이터의 "내 재화로 뽑기"와 확률 계산에 채웁니다. 두 곳의 재화는 그 뒤로 따로 관리됩니다. 처음에는 30초쯤 걸릴 수 있습니다.</p>
				<form method="post" action="${ctx}/link/fetch.do" class="inline-form add-form"
					onsubmit="this.querySelector('button').disabled=true; this.querySelector('button').textContent='가져오는 중…';">
					<c:if test="${not empty bannerId}"><input type="hidden" name="banner" value="${bannerId}"></c:if>
					<input type="hidden" name="game" value="${game.id}">
				<c:if test="${fromProbability}"><input type="hidden" name="from" value="probability"></c:if>
					<input type="hidden" name="email" value="${fn:escapeXml(codeSentTo)}">
					<input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
					<input type="text" name="code" maxlength="12" placeholder="인증 코드" autocomplete="one-time-code" inputmode="numeric" required>
					<button type="submit" class="button small">재화 가져오기</button>
				</form>
			</section>
		</c:if>
	</c:otherwise>
	</c:choose>
</c:if>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
