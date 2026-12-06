package pickup.member.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import pickup.member.MemberVO;

/** 지금 로그인한 사람 */
public final class Login {

	private Login() {
	}

	/** 로그인하지 않았으면 null */
	public static MemberVO member(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		return session == null ? null : (MemberVO) session.getAttribute(AdminFilter.LOGIN_MEMBER);
	}
}
