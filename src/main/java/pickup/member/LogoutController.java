package pickup.member;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.common.framework.Controller;

/** 로그아웃(F-03). GET /member/logout.do. 세션을 지우고(모든 정보 삭제) 첫 화면으로 보낸다. */
public class LogoutController implements Controller {

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		HttpSession session = request.getSession(false); // 세션 가져오기(없으면 새로 만들지 않는다)
		if (session != null) {
			session.invalidate(); // 세션 삭제(모든 정보 삭제)
		}
		return "redirect:/";
	}
}
