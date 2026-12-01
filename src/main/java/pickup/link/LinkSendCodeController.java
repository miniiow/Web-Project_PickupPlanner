package pickup.link;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** 인증 코드 보내기(F-56 1단계). POST /link/sendCode.do (email, banner 또는 game). 1분에 한 번만 보낸다. */
public class LinkSendCodeController extends LinkPageController {

	private static final String LAST_SEND = "linkLastSend";
	private static final long SEND_INTERVAL_MS = 60_000;

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		HttpSession session = request.getSession();
		Context ctx = context(request);
		if (ctx == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return null;
		}
		if (!consented(session)) {
			return show(request, response, "먼저 실험적 기능 안내를 확인해 주세요.", null, true);
		}
		LinkService.Setup setup = linkService.setup(request.getServletContext(), ctx.game());
		if (setup == null) {
			return show(request, response, "이 게임은 계정 연동 방법이 없습니다. 재화를 직접 입력해 주세요(F-57).", null, true);
		}
		String email = request.getParameter("email") == null ? "" : request.getParameter("email").trim();

		Long last = (Long) session.getAttribute(LAST_SEND);
		long now = System.currentTimeMillis();
		if (last != null && now - last < SEND_INTERVAL_MS) {
			return show(request, response, "인증 코드는 1분에 한 번만 보낼 수 있습니다. 잠시 뒤에 다시 해 주세요.", email, true);
		}
		LinkService.Result result = linkService.sendCode(setup, email);
		if (result.ok()) {
			session.setAttribute(LAST_SEND, now);
		}
		return show(request, response, result.message(), result.ok() ? email : null, !result.ok());
	}
}
