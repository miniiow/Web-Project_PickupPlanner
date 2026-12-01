package pickup.link;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 계정 연동 화면: 비공식 연동 경고(F-55)와 연동 입력(F-56). 로그인 없이 쓸 수 있다(2026-11-29 결정).
 * GET /link/form.do?banner= (돌아갈 시뮬레이터 배너) 또는 ?game=
 */
public class LinkFormController extends LinkPageController {

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		return show(request, response, null, null, false);
	}
}
