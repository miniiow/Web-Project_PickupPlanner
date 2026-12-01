package pickup.link;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.gacha.SimulatorSession;
import pickup.gacha.engine.Wallet;

/**
 * 게임 계정 재화 가져오기(F-56 2단계). POST /link/fetch.do (email, code, banner 또는 game)
 * 성공하면 가져온 재화를 "내 재화로 뽑기"(F-14)의 보유 재화에 채우고 시뮬레이터(또는 배너 목록)로 돌아간다.
 */
public class LinkFetchController extends LinkPageController {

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
		String code = request.getParameter("code") == null ? null : request.getParameter("code").trim();

		LinkService.Result result = linkService.fetch(setup, ctx.game().getId(), email, code);
		if (!result.ok()) {
			return show(request, response, result.message(), email, true);
		}
		// 사용자가 고칠 수 있다(F-20 과 같은 방식).
		HashMap<Long, Wallet> wallets = SimulatorSession.wallets(session);
		Wallet wallet = wallets.computeIfAbsent(ctx.game().getId(), id -> new Wallet());
		for (Map.Entry<Long, Long> e : result.balances().entrySet()) {
			wallet.setBalance(e.getKey(), e.getValue());
		}
		SimulatorSession.saveWallets(session, wallets);
		SimulatorSession.setMode(session, SimulatorSession.MODE_WALLET);
		SimulatorSession.setFlash(session, result.message());
		return "redirect:" + (ctx.bannerId() == null
				? "/banner/list.do?game=" + ctx.game().getId()
				: "/gacha/simulator.do?banner=" + ctx.bannerId());
	}
}
