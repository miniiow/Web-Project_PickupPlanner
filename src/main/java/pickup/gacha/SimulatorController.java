package pickup.gacha;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.common.framework.Controller;
import pickup.common.web.Params;
import pickup.gacha.engine.BannerProgress;
import pickup.gacha.engine.GachaEngine;
import pickup.gacha.engine.GachaState;
import pickup.gacha.engine.Wallet;
import pickup.gacha.save.MemberGachaService;
import pickup.gacha.save.PickupMemberGachaService;
import pickup.game.CurrencySetup;
import pickup.member.MemberVO;
import pickup.member.security.Login;

/**
 * 가챠 시뮬레이터 화면(F-08~F-14). GET /gacha/simulator.do?banner=ID
 * 뽑기·처음부터·뽑기 방식·보유 재화·시작 상태는 pickup.gacha.process 의 처리 컨트롤러가 하고 이 화면으로 돌아온다.
 * 비회원의 상태는 세션에 두고(F-15, SimulatorSession), 회원은 저장해 둔 상태를 불러온다(F-16).
 */
public class SimulatorController implements Controller {

	private final SimulatorService simulatorService = new PickupSimulatorService();
	private final MemberGachaService memberGachaService = new PickupMemberGachaService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long bannerId = Params.toLong(request.getParameter("banner"));
		SimBanner banner = bannerId == null ? null : simulatorService.loadBanner(bannerId);
		if (banner == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return null;
		}
		HttpSession session = request.getSession();
		GachaState state = SimulatorSession.state(session);
		MemberVO member = Login.member(request);
		if (member != null) {
			memberGachaService.load(member.getId(), banner, state);
		}
		BannerProgress progress = state.progress(bannerId);
		long gameId = banner.getDetail().getGameId();
		CurrencySetup setup = simulatorService.getCurrencySetup(gameId);
		Wallet wallet = SimulatorSession.wallets(session).get(gameId);

		request.setAttribute("sim", banner);
		request.setAttribute("banner", banner.getDetail());
		request.setAttribute("pageTitle", banner.getDetail().getName() + " 시뮬레이터");
		request.setAttribute("pullCount", progress.getPullCount());
		request.setAttribute("obtained", progress.getObtainedPickups());
		request.setAttribute("pickups", simulatorService.allPickups(banner));
		request.setAttribute("rarityCounts", simulatorService.rarityCounts(banner, progress));
		request.setAttribute("obtainedGroups", simulatorService.obtainedGroups(banner, progress));
		request.setAttribute("guarantees", simulatorService.guaranteeStatuses(banner, progress));
		if (banner.isPullable()) {
			request.setAttribute("missCount", state.getMissCount(banner.getRule(), bannerId));
			request.setAttribute("nextPityRate", simulatorService.nextPityRate(banner, state));
			Integer ceiling = GachaEngine.pityCeiling(banner.getRule());
			request.setAttribute("maxMiss", ceiling == null ? SimulatorService.MAX_COUNT : ceiling - 1);
		}
		request.setAttribute("maxCount", SimulatorService.MAX_COUNT);

		request.setAttribute("mode", SimulatorSession.mode(session));
		request.setAttribute("currencySetup", setup);
		request.setAttribute("wallet", wallet);
		if (wallet != null && setup.isUsable()) {
			request.setAttribute("pullsAvailable", wallet.countPulls(setup));
		}

		request.setAttribute("lastResults", SimulatorSession.lastResults(session).get(bannerId));
		request.setAttribute("flash", SimulatorSession.takeFlash(session));
		return "/WEB-INF/views/simulator/simulator.jsp";
	}
}
