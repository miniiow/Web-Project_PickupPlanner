package pickup.member;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.member.security.AdminFilter;
import pickup.member.security.Csrf;
import pickup.member.security.PasswordHasher;

/** 로그인(F-02). 1차에는 회원가입이 없어서 관리자만 로그인한다. */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final int LOGIN_ID_MAX = 20;
	private static final int PASSWORD_MAX = 100;

	private final transient MemberService authService = new PickupMemberService();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		HttpSession session = request.getSession(false);
		if (session != null && session.getAttribute(AdminFilter.LOGIN_MEMBER) != null) {
			response.sendRedirect(request.getContextPath() + afterLogin(request.getParameter("next"),
					(LoginMember) session.getAttribute(AdminFilter.LOGIN_MEMBER)));
			return;
		}
		forward(request, response, null);
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		String loginId = request.getParameter("loginId");
		String raw = request.getParameter("password");
		if (loginId == null || loginId.isBlank() || raw == null || raw.isEmpty()) {
			forward(request, response, "아이디와 비밀번호를 입력해 주세요.");
			return;
		}
		if (loginId.length() > LOGIN_ID_MAX || raw.length() > PASSWORD_MAX) {
			forward(request, response, "아이디 또는 비밀번호가 맞지 않습니다.");
			return;
		}
		char[] password = raw.toCharArray();
		LoginMember member;
		try {
			member = authService.login(loginId.trim(), password);
		} finally {
			PasswordHasher.clear(password);
		}
		if (member == null) {
			forward(request, response, "아이디 또는 비밀번호가 맞지 않습니다.");
			return;
		}

		HttpSession session = request.getSession();
		request.changeSessionId(); // 로그인 전 세션 ID 를 그대로 쓰지 않는다.
		session.setAttribute(AdminFilter.LOGIN_MEMBER, member);
		Csrf.issue(session);
		response.sendRedirect(request.getContextPath() + afterLogin(request.getParameter("next"), member));
	}

	/** 같은 사이트 안의 주소로만 돌려보낸다. */
	private static String afterLogin(String next, LoginMember member) {
		if (next != null && next.startsWith("/") && !next.startsWith("//") && !next.contains("\\")) {
			return next;
		}
		return member.isAdmin() ? "/admin/banners" : "/banners";
	}

	private static void forward(HttpServletRequest request, HttpServletResponse response, String error)
			throws ServletException, IOException {
		request.setAttribute("pageTitle", "로그인");
		request.setAttribute("loginError", error);
		request.setAttribute("next", request.getParameter("next"));
		request.setAttribute("loginId", request.getParameter("loginId"));
		request.getRequestDispatcher("/WEB-INF/views/member/login.jsp").forward(request, response);
	}
}
