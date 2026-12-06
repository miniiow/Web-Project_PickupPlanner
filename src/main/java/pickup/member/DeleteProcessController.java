package pickup.member;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.SiteNotice;
import pickup.member.security.Login;

/** 회원 탈퇴(F-06). POST /member/deleteProcess.do (agree=Y). 확인한 뒤에만 지우고 로그인 상태를 해제한다. */
public class DeleteProcessController implements Controller {

	private final MemberService memberService = new PickupMemberService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		if (!"Y".equals(request.getParameter("agree"))) {
			return MyPageController.show(request, memberService, "탈퇴하려면 삭제 안내에 동의해 주세요.");
		}
		String problem = memberService.withdraw(Login.member(request));
		if (problem != null) {
			return MyPageController.show(request, memberService, problem);
		}
		request.getSession().invalidate();
		SiteNotice.set(request, "탈퇴했습니다. 저장해 둔 데이터는 모두 삭제했습니다.");
		return "redirect:/banner/list.do";
	}
}
