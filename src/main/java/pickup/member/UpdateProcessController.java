package pickup.member;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.SiteNotice;
import pickup.member.security.AdminFilter;
import pickup.member.security.Login;
import pickup.member.security.PasswordHasher;

/** 내 정보 수정(F-05). POST /member/updateProcess.do (name, email, currentPassword, newPassword, newPasswordCheck) */
public class UpdateProcessController implements Controller {

	private final MemberService memberService = new PickupMemberService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		MemberVO member = Login.member(request);
		char[] current = Passwords.read(request, "currentPassword");
		char[] next = Passwords.read(request, "newPassword");
		char[] check = Passwords.read(request, "newPasswordCheck");
		try {
			if (!java.util.Arrays.equals(next, check)) {
				return MyPageController.show(request, memberService, "새 비밀번호 확인이 새 비밀번호와 다릅니다.");
			}
			String problem = memberService.update(member.getId(), request.getParameter("name"),
					request.getParameter("email"), current, next);
			if (problem != null) {
				return MyPageController.show(request, memberService, problem);
			}
		} finally {
			PasswordHasher.clear(current);
			PasswordHasher.clear(next);
			PasswordHasher.clear(check);
		}
		// 머리말에 보이는 이름도 바꾼다.
		request.getSession().setAttribute(AdminFilter.LOGIN_MEMBER, new MemberVO(member.getId(), member.getLoginId(),
				request.getParameter("name").trim(), member.getRole()));
		SiteNotice.set(request, "내 정보를 수정했습니다.");
		return "redirect:/member/my.do";
	}
}
