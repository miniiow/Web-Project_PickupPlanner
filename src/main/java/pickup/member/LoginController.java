package pickup.member;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.common.framework.Controller;
import pickup.member.security.AdminFilter;

/**
 * 로그인 폼(F-02). GET /member/login.do. 처리는 LoginProcessController(/member/loginProcess.do).
 * 1차에는 회원가입이 없어서 관리자만 로그인한다.
 */
public class LoginController implements Controller {

	private static final String VIEW = "/WEB-INF/views/member/login.jsp";

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false);
		MemberVO member = session == null ? null : (MemberVO) session.getAttribute(AdminFilter.LOGIN_MEMBER);
		if (member != null) {
			return "redirect:" + afterLogin(request.getParameter("next"), member);
		}
		return show(request, null);
	}

	/** 로그인 화면에 보일 값을 넣고 JSP 경로를 돌려준다. 처리에 실패했을 때도 쓴다. */
	static String show(HttpServletRequest request, String error) {
		request.setAttribute("pageTitle", "로그인");
		request.setAttribute("loginError", error);
		request.setAttribute("next", request.getParameter("next"));
		request.setAttribute("loginId", request.getParameter("loginId"));
		return VIEW;
	}

	/** 로그인 뒤 갈 곳. 같은 사이트 안의 주소로만 돌려보낸다. */
	static String afterLogin(String next, MemberVO member) {
		if (next != null && next.startsWith("/") && !next.startsWith("//") && !next.contains("\\")) {
			return next;
		}
		return member.isAdmin() ? "/admin/banner/list.do" : "/banner/list.do";
	}
}
