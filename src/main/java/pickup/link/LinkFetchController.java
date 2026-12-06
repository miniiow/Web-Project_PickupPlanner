package pickup.link;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.gacha.SimulatorSession;
import pickup.gacha.engine.Wallet;
import pickup.member.MemberVO;
import pickup.member.security.Csrf;
import pickup.member.security.Login;
import pickup.probability.ProbabilityFormController;
import pickup.wallet.PickupWalletService;
import pickup.wallet.WalletService;

/**
 * 게임 계정 재화 가져오기(F-56 2단계). POST /link/fetch.do (email, code, banner 또는 game, from=probability)
 * 성공하면 가져온 재화를 시뮬레이터(F-14)와 확률 계산의 보유 재화에 채우고, 온 화면으로 돌아간다.
 * 회원은 DB 에 저장되므로 CSRF 토큰을 확인한다.
 */
public class LinkFetchController extends LinkPageController {

	private final WalletService walletService = new PickupWalletService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		MemberVO member = Login.member(request);
		if (member != null && !Csrf.isValid(request)) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return null;
		}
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
		// 사용자가 고칠 수 있다(F-20 과 같은 방식). 시뮬레이터용과 계산용을 같은 값으로 채우고 그 뒤로는 따로 쓴다.
		long gameId = ctx.game().getId();
		boolean saved = true;
		for (String usage : new String[] { WalletService.SIM, WalletService.CALC }) {
			Wallet old = walletService.wallets(session, usage).get(gameId);
			Wallet wallet = old == null ? new Wallet() : old.copy();
			// 가져오지 못한 재화는 입력해 둔 값을 그대로 둔다.
			result.balances().forEach(wallet::setBalance);
			saved &= walletService.put(session, member, usage, gameId, wallet);
		}
		String message = saved ? result.message() : result.message() + " 계정에는 저장하지 못해 로그아웃하면 사라집니다.";
		if (fromProbability(request)) {
			session.setAttribute(ProbabilityFormController.FLASH, message);
			return "redirect:/probability/form.do" + (ctx.bannerId() == null
					? "?game=" + gameId
					: "?banner=" + ctx.bannerId());
		}
		SimulatorSession.setMode(session, SimulatorSession.MODE_WALLET);
		SimulatorSession.setFlash(session, message);
		return "redirect:" + (ctx.bannerId() == null
				? "/banner/list.do?game=" + gameId
				: "/gacha/simulator.do?banner=" + ctx.bannerId());
	}
}
