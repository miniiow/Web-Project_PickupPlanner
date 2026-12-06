package pickup.member;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.common.framework.Controller;
import pickup.gacha.SimulatorSession;
import pickup.member.security.AdminFilter;
import pickup.member.security.Csrf;
import pickup.member.security.PasswordHasher;
import pickup.wallet.PickupWalletService;
import pickup.wallet.WalletService;

/**
 * 로그인 처리(F-02). POST /member/loginProcess.do (loginId, password, next)
 * 성공하면 next 또는 첫 화면(관리자는 관리 화면)으로 보내고, 실패하면 로그인 폼을 다시 보여 준다.
 */
public class LoginProcessController implements Controller {

	private static final int LOGIN_ID_MAX = 20;
	private static final int PASSWORD_MAX = 100;

	private final MemberService memberService = new PickupMemberService();
	private final WalletService walletService = new PickupWalletService();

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
		// 비회원일 때의 천장 상태는 회원의 저장된 상태와 합치지 않고 버린다(F-02).
		SimulatorSession.discard(session);
		// 보유 재화는 회원이 저장해 둔 것으로 바꾼다.
		walletService.restore(session, member.getId());
		Csrf.issue(session);
		return "redirect:" + LoginController.afterLogin(request.getParameter("next"), member);
	}
}
