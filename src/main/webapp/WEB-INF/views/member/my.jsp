<%@ page contentType="text/html; charset=UTF-8" %>
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>

<section class="panel narrow">
	<h1 class="page-title">내 정보</h1>
	<c:if test="${not empty formError}"><p class="form-error"><c:out value="${formError}"/></p></c:if>
	<form method="post" action="${ctx}/member/updateProcess.do" class="stack-form">
		<input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
		<label>아이디 <span class="hint">(바꿀 수 없습니다)</span>
			<input type="text" value="${fn:escapeXml(profile.loginId)}" disabled>
		</label>
		<label>이름
			<input type="text" name="name" maxlength="50" required value="${fn:escapeXml(name)}">
		</label>
		<label>이메일 주소
			<input type="text" name="email" maxlength="100" required value="${fn:escapeXml(email)}">
		</label>
		<fieldset>
			<legend>비밀번호 바꾸기 <span class="hint">(바꾸지 않으면 비워 두세요)</span></legend>
			<label>기존 비밀번호
				<input type="password" name="currentPassword" maxlength="100" autocomplete="current-password">
			</label>
			<label>새 비밀번호
				<input type="password" name="newPassword" maxlength="100" autocomplete="new-password">
			</label>
			<label>새 비밀번호 확인
				<input type="password" name="newPasswordCheck" maxlength="100" autocomplete="new-password">
			</label>
		</fieldset>
		<button type="submit" class="button">저장</button>
	</form>
</section>

<c:if test="${!sessionScope.loginMember.admin}">
	<section class="panel narrow">
		<h2 class="section-title">회원 탈퇴</h2>
		<p class="hint">탈퇴하면 천장 상태, 재화 계획, 뽑기 기록이 모두 삭제되며 되돌릴 수 없습니다.</p>
		<form method="post" action="${ctx}/member/deleteProcess.do" class="stack-form"
			onsubmit="return confirm('정말 탈퇴할까요? 삭제한 데이터는 되돌릴 수 없습니다.');">
			<input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
			<label class="check"><input type="checkbox" name="agree" value="Y" required> 데이터가 모두 삭제되는 것을 확인했습니다.</label>
			<button type="submit" class="button ghost">탈퇴</button>
		</form>
	</section>
</c:if>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
