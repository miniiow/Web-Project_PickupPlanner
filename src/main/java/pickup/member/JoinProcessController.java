package pickup.member;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.SiteNotice;
import pickup.member.security.PasswordHasher;

/** 회원가입 처리(F-01). POST /member/joinProcess.do (loginId, password, passwordCheck, name, email) */
public class JoinProcessController implements Controller {

	private final MemberService memberService = new PickupMemberService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		char[] password = Passwords.read(request, "password");
		char[] check = Passwords.read(request, "passwordCheck");
		try {
			if (!java.util.Arrays.equals(password, check)) {
				return JoinController.show(request, "비밀번호 확인이 비밀번호와 다릅니다.");
			}
			String problem = memberService.join(request.getParameter("loginId"), password,
					request.getParameter("name"), request.getParameter("email"));
			if (problem != null) {
				return JoinController.show(request, problem);
			}
		} finally {
			PasswordHasher.clear(password);
			PasswordHasher.clear(check);
		}
		SiteNotice.set(request, "회원가입을 마쳤습니다. 로그인해 주세요.");
		return "redirect:/member/login.do";
	}
}
