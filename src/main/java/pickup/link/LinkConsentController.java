package pickup.link;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 비공식 연동 경고 확인(F-55). POST /link/consent.do (agree=Y, banner 또는 game). 확인한 사실은 세션에만 둔다. */
public class LinkConsentController extends LinkPageController {

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		if (!"Y".equals(request.getParameter("agree"))) {
			return show(request, response, "안내를 확인하고 체크해야 연동할 수 있습니다. 재화는 직접 입력해서 쓸 수 있습니다(F-57).", null, true);
		}
		request.getSession().setAttribute(CONSENT, Boolean.TRUE);
		return show(request, response, null, null, false);
	}
}
