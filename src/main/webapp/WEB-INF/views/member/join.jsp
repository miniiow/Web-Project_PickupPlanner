<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>

<section class="panel narrow">
	<h1 class="page-title">회원가입</h1>
	<c:if test="${not empty formError}"><p class="form-error"><c:out value="${formError}"/></p></c:if>
	<form method="post" action="${pageContext.request.contextPath}/member/joinProcess.do" class="stack-form">
		<label>아이디 <span class="hint">(영문·숫자 20자 이하)</span>
			<input type="text" name="loginId" maxlength="20" autocomplete="username" required value="${fn:escapeXml(loginId)}">
		</label>
		<label>비밀번호 <span class="hint">(영문·숫자·특수문자 중 2종류면 10자, 3종류면 8자 이상. 123처럼 이어지는 숫자는 불가)</span>
			<input type="password" name="password" maxlength="100" autocomplete="new-password" required>
		</label>
		<label>비밀번호 확인
			<input type="password" name="passwordCheck" maxlength="100" autocomplete="new-password" required>
		</label>
		<label>이름
			<input type="text" name="name" maxlength="50" autocomplete="name" required value="${fn:escapeXml(name)}">
		</label>
		<label>이메일 주소
			<input type="text" name="email" maxlength="100" autocomplete="email" required value="${fn:escapeXml(email)}">
		</label>
		<button type="submit" class="button">가입</button>
	</form>
</section>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
