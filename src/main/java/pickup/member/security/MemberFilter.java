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

/**
 * 회원 전용 화면 접근 제한(Sec-002). 로그인하지 않았으면 로그인 화면으로 보낸다. POST 는 CSRF 토큰도 확인한다.
 * 본인 데이터만 다루는 것(Sec-001)은 각 조회·삭제에서 회원 번호를 조건으로 넣어 지킨다.
 */
@WebFilter(urlPatterns = { "/member/my.do", "/member/updateProcess.do", "/member/deleteProcess.do", "/record/*",
		"/planner/saveProcess.do", "/planner/list.do", "/planner/load.do" })
public class MemberFilter extends HttpFilter {

	private static final long serialVersionUID = 1L;

	@Override
	protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
			throws IOException, ServletException {
		if (Login.member(request) == null) {
			// 처리 URI(POST)는 로그인 뒤에 다시 열 수 없으므로 화면 주소로 돌려보낸다.
			String next = request.getServletPath();
			if (!"GET".equals(request.getMethod())) {
				next = next.startsWith("/planner/") ? "/planner/form.do" : "/banner/list.do";
			} else if (request.getQueryString() != null) {
				next += "?" + request.getQueryString();
			}
			response.sendRedirect(request.getContextPath() + "/member/login.do?next="
					+ URLEncoder.encode(next, StandardCharsets.UTF_8));
			return;
		}
		if ("POST".equals(request.getMethod()) && !Csrf.isValid(request)) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
		chain.doFilter(request, response);
	}
}
