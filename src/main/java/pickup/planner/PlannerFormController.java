package pickup.planner;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.banner.BannerOptionVO;
import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.common.framework.Controller;
import pickup.common.web.Params;
import pickup.gacha.PickupSimulatorService;
import pickup.gacha.SimBanner;
import pickup.gacha.SimulatorService;
import pickup.gacha.SimulatorSession;
import pickup.gacha.engine.Wallet;
import pickup.game.GameVO;
import pickup.wallet.PickupWalletService;
import pickup.wallet.WalletService;

/**
 * 재화 플래너(F-20~F-31, F-35). GET /planner/form.do?game=&banner= (+ 입력값, calc=1 이면 계산)
 * 데이터를 바꾸지 않는 계산이라 GET 으로 받는다. 파라미터 이름은 {@link PlanInput}.
 */
public class PlannerFormController implements Controller {

	private static final String VIEW = "/WEB-INF/views/planner/form.jsp";

	private final BannerService bannerService = new PickupBannerService();
	private final SimulatorService simulatorService = new PickupSimulatorService();
	private final PlannerService plannerService = new PickupPlannerService();
	private final WalletService walletService = new PickupWalletService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		request.setAttribute("pageTitle", "재화 플래너");
		List<GameVO> games = bannerService.getGames();
		request.setAttribute("games", games);
		if (games.isEmpty()) {
			return VIEW;
		}
		Long requested = Params.toLong(request.getParameter("game"));
		GameVO game = games.stream().filter(g -> requested != null && g.getId() == requested).findFirst()
				.orElse(games.get(0));
		request.setAttribute("game", game);
		List<BannerOptionVO> banners = bannerService.getBannerOptions(game.getId());
		request.setAttribute("banners", banners);

		Long bannerId = Params.toLong(request.getParameter("banner"));
		if (bannerId == null) {
			return VIEW;
		}
		BannerOptionVO banner = banners.stream().filter(b -> b.getId() == bannerId).findFirst().orElse(null);
		if (banner == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return null;
		}
		boolean calc = "1".equals(request.getParameter("calc"));
		PlanInput input;
		if (calc) {
			input = PlanInput.read(request, game.getId(), bannerId);
		} else {
			input = new PlanInput(game.getId(), bannerId);
			input.setBasis(request.getParameter("basis"));
			prefill(request.getSession(false), input);
		}

		PlannerService.Choices choices = plannerService.getChoices(input, banner);
		request.setAttribute("banner", banner);
		request.setAttribute("input", input);
		request.setAttribute("choices", choices);
		request.setAttribute("setup", plannerService.getCurrencySetup(game.getId()));
		SimBanner sim = simulatorService.loadBanner(bannerId);
		if (sim != null && sim.isPullable()) {
			request.setAttribute("pickups", simulatorService.allPickups(sim));
			request.setAttribute("pityRarity", sim.getPityRarityName());
		}
		if (calc) {
			PlannerService.Calculation calculation = plannerService.calculate(input, choices);
			request.setAttribute("formError", calculation.problem());
			request.setAttribute("result", calculation.result());
		}
		// 비회원이 로그인한 뒤 같은 계산으로 돌아올 주소
		String query = request.getQueryString();
		request.setAttribute("returnTo", URLEncoder.encode("/planner/form.do" + (query == null ? "" : "?" + query),
				StandardCharsets.UTF_8));
		return VIEW;
	}

	/** 확률 계산에 저장했거나 연동으로 가져온 재화, 없으면 시뮬레이터의 재화를 채워 둔다(F-20). */
	private void prefill(HttpSession session, PlanInput input) {
		if (session == null) {
			return;
		}
		Wallet wallet = walletService.wallets(session, WalletService.CALC).get(input.getGameId());
		if (wallet == null) {
			wallet = SimulatorSession.wallets(session).get(input.getGameId());
		}
		if (wallet != null) {
			input.getAmounts().putAll(wallet.getBalances());
		}
	}
}
