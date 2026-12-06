package pickup.member;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;

/** 회원가입 폼(F-01). GET /member/join.do */
public class JoinController implements Controller {

	private static final String VIEW = "/WEB-INF/views/member/join.jsp";

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		return show(request, null);
	}

	/** 처리에 실패했을 때도 쓴다. 비밀번호는 다시 채우지 않는다. */
	static String show(HttpServletRequest request, String error) {
		request.setAttribute("pageTitle", "회원가입");
		request.setAttribute("formError", error);
		request.setAttribute("loginId", request.getParameter("loginId"));
		request.setAttribute("name", request.getParameter("name"));
		request.setAttribute("email", request.getParameter("email"));
		return VIEW;
	}
}
