package pickup.member.security;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.member.MemberVO;

/**
 * 관리자 화면 접근 제한(Sec-003).
 * 로그인하지 않았으면 로그인 화면으로, 관리자가 아니면 403. POST 는 CSRF 토큰도 확인한다.
 */
@WebFilter("/admin/*")
public class AdminFilter extends HttpFilter {

	private static final long serialVersionUID = 1L;

	public static final String LOGIN_MEMBER = "loginMember";

	@Override
	protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws IOException, ServletException {
		HttpSession session = request.getSession(false);
		MemberVO member = session == null ? null : (MemberVO) session.getAttribute(LOGIN_MEMBER);
		if (member == null) {
			String next = request.getRequestURI().substring(request.getContextPath().length());
			if (request.getQueryString() != null && "GET".equals(request.getMethod())) {
				next += "?" + request.getQueryString();
			}
			response.sendRedirect(request.getContextPath() + "/member/login.do?next="
					+ URLEncoder.encode(next, StandardCharsets.UTF_8));
			return;
		}
		if (!member.isAdmin()) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
		if ("POST".equals(request.getMethod()) && !Csrf.isValid(request)) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
		chain.doFilter(request, response);
	}
}
