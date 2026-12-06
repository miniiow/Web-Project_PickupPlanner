package pickup.member;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.member.security.Login;

/** 내 정보 화면(F-04). GET /member/my.do. 로그인 확인은 MemberFilter 가 한다. */
public class MyPageController implements Controller {

	private static final String VIEW = "/WEB-INF/views/member/my.jsp";

	private final MemberService memberService = new PickupMemberService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		return show(request, memberService, null);
	}

	/** 수정·탈퇴에 실패했을 때도 쓴다. 입력하던 이름·이메일은 남긴다. */
	static String show(HttpServletRequest request, MemberService memberService, String error) {
		MemberProfileVO profile = memberService.getProfile(Login.member(request).getId());
		request.setAttribute("pageTitle", "내 정보");
		request.setAttribute("profile", profile);
		request.setAttribute("formError", error);
		String name = request.getParameter("name");
		String email = request.getParameter("email");
		request.setAttribute("name", name == null ? profile.getName() : name);
		request.setAttribute("email", email == null ? profile.getEmail() : email);
		return VIEW;
	}
}
