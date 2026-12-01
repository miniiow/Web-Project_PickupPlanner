package pickup.member;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.common.framework.Controller;
import pickup.member.security.AdminFilter;
import pickup.member.security.Csrf;
import pickup.member.security.PasswordHasher;

/**
 * 로그인 처리(F-02). POST /member/loginProcess.do (loginId, password, next)
 * 성공하면 관리자 화면(또는 next)으로 보내고, 실패하면 로그인 폼을 다시 보여 준다.
 */
public class LoginProcessController implements Controller {

	private static final int LOGIN_ID_MAX = 20;
	private static final int PASSWORD_MAX = 100;

	private final MemberService memberService = new PickupMemberService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		String loginId = request.getParameter("loginId");
		String raw = request.getParameter("password");
		if (loginId == null || loginId.isBlank() || raw == null || raw.isEmpty()) {
			return LoginController.show(request, "아이디와 비밀번호를 입력해 주세요.");
		}
		if (loginId.length() > LOGIN_ID_MAX || raw.length() > PASSWORD_MAX) {
			return LoginController.show(request, "아이디 또는 비밀번호가 맞지 않습니다.");
		}
		char[] password = raw.toCharArray();
		MemberVO member;
		try {
			member = memberService.login(loginId.trim(), password);
		} finally {
			PasswordHasher.clear(password);
		}
		if (member == null) {
			return LoginController.show(request, "아이디 또는 비밀번호가 맞지 않습니다.");
		}

		HttpSession session = request.getSession();
		request.changeSessionId(); // 로그인 전 세션 ID 를 그대로 쓰지 않는다.
		session.setAttribute(AdminFilter.LOGIN_MEMBER, member);
		Csrf.issue(session);
		return "redirect:" + LoginController.afterLogin(request.getParameter("next"), member);
	}
}
