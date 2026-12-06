<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="panel narrow">
	<h1 class="page-title">로그인</h1>
	<c:if test="${not empty loginError}">
		<p class="form-error"><c:out value="${loginError}"/></p>
	</c:if>
	<form method="post" action="${pageContext.request.contextPath}/member/loginProcess.do" class="stack-form">
		<c:if test="${not empty next}"><input type="hidden" name="next" value="${fn:escapeXml(next)}"></c:if>
		<label>아이디
			<input type="text" name="loginId" maxlength="20" autocomplete="username" required value="${fn:escapeXml(loginId)}">
		</label>
		<label>비밀번호
			<input type="password" name="password" maxlength="100" autocomplete="current-password" required>
		</label>
		<button type="submit" class="button">로그인</button>
	</form>
	<p class="hint">아직 계정이 없으면 <a href="${pageContext.request.contextPath}/member/join.do">회원가입</a>. 시뮬레이터, 확률 계산, 재화 플래너는 로그인 없이 쓸 수 있습니다.</p>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
