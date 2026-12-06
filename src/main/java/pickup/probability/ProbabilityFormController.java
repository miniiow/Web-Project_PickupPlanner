package pickup.probability;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.common.framework.Controller;
import pickup.common.web.Params;
import pickup.common.web.Pick;
import pickup.gacha.PickupSimulatorService;
import pickup.gacha.SimBanner;
import pickup.gacha.SimulatorService;
import pickup.gacha.engine.Wallet;
import pickup.game.CurrencySetup;
import pickup.game.GameVO;
import pickup.wallet.PickupWalletService;
import pickup.wallet.WalletService;

/**
 * 획득 확률 계산(F-18)과 필요 횟수 계산(F-19). GET /probability/form.do
 * 파라미터: game, banner, miss, done(이미 뽑은 횟수), obtained·target(여러 개), count(뽑을 수 있는 횟수), goal(목표 확률 %), calc=1
 * 데이터를 바꾸지 않는 계산이라 GET 으로 받는다.
 */
public class ProbabilityFormController implements Controller {

	/** 다음 화면에 한 번만 보일 안내(재화 저장·연동 결과) */
	public static final String FLASH = "probabilityFlash";
	private static final String VIEW = "/WEB-INF/views/probability/form.jsp";
	/** 그래프에 보일 점의 수 */
	private static final int CHART_POINTS = 120;

	private final BannerService bannerService = new PickupBannerService();
	private final SimulatorService simulatorService = new PickupSimulatorService();
	private final ProbabilityService probabilityService = new PickupProbabilityService();
	private final WalletService walletService = new PickupWalletService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		request.setAttribute("pageTitle", "획득 확률 계산");
		List<GameVO> games = bannerService.getGames();
		request.setAttribute("games", games);
		if (games.isEmpty()) {
			return VIEW;
		}
		Long bannerId = Params.toLong(request.getParameter("banner"));
		SimBanner banner = bannerId == null ? null : simulatorService.loadBanner(bannerId);
		if (bannerId != null && banner == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return null;
		}
		long gameId = banner != null ? banner.getDetail().getGameId() : pickGame(games, request.getParameter("game"));
		request.setAttribute("gameId", gameId);
		request.setAttribute("banners", bannerService.getBannerOptions(gameId));
		if (banner == null) {
			return VIEW;
		}
		request.setAttribute("sim", banner);
		request.setAttribute("pickups", simulatorService.allPickups(banner));

		Set<Long> obtained = Pick.ids(request, "obtained");
		Set<Long> targets = Pick.ids(request, "target");
		request.setAttribute("obtainedIds", obtained);
		request.setAttribute("targetIds", targets);
		Integer owned = holdings(request, gameId);
		if (!"1".equals(request.getParameter("calc"))) {
			return VIEW;
		}

		Integer miss = Params.toInt(request.getParameter("miss"));
		Integer done = Params.toInt(request.getParameter("done"));
		String countText = request.getParameter("count");
		Integer count = Params.toInt(countText);
		String goalText = request.getParameter("goal");
		BigDecimal goal = null;
		if (goalText != null && !goalText.isBlank()) {
			try {
				goal = new BigDecimal(goalText.trim());
			} catch (NumberFormatException e) {
				goal = BigDecimal.valueOf(-1);
			}
			if (goal.signum() <= 0 || goal.compareTo(BigDecimal.valueOf(100)) >= 0) {
				return fail(request, "목표 확률은 0보다 크고 100보다 작은 숫자로 입력해 주세요.");
			}
		}
		if (countText == null || countText.isBlank()) {
			// 비워 두면 보유 재화로 뽑을 수 있는 횟수로 계산한다.
			if (owned != null) {
				count = Math.min(owned, ProbabilityService.MAX_PULLS);
				request.setAttribute("fromHoldings", true);
			} else if (goal == null) {
				return fail(request, "뽑을 수 있는 횟수나 목표 확률을 입력해 주세요.");
			}
		} else if (count == null || count < 0 || count > ProbabilityService.MAX_PULLS) {
			return fail(request, "뽑을 수 있는 횟수는 0부터 " + ProbabilityService.MAX_PULLS + "까지의 정수로 입력해 주세요.");
		}

		ProbabilityService.Curve curve = probabilityService.curve(banner, miss, done, obtained, targets,
				ProbabilityService.MAX_PULLS);
		if (curve.problem() != null) {
			return fail(request, curve.problem());
		}
		if (count != null) {
			request.setAttribute("count", count);
			request.setAttribute("percent", percentText(curve.percent(count)));
		}
		if (goal != null) {
			request.setAttribute("goalText", goal.stripTrailingZeros().toPlainString());
			request.setAttribute("needed", curve.pullsFor(goal.doubleValue()));
			request.setAttribute("goalAsked", true);
		}
		chart(request, curve, count);
		return VIEW;
	}

	/** 보유 재화 칸에 값을 넣고, 그 재화로 뽑을 수 있는 횟수를 돌려준다. 저장한 재화가 없으면 null */
	private Integer holdings(HttpServletRequest request, long gameId) {
		CurrencySetup setup = simulatorService.getCurrencySetup(gameId);
		request.setAttribute("currencySetup", setup);
		HttpSession session = request.getSession();
		Object flash = session.getAttribute(FLASH);
		session.removeAttribute(FLASH);
		request.setAttribute("flash", flash);
		Wallet wallet = walletService.wallets(session, WalletService.CALC).get(gameId);
		request.setAttribute("wallet", wallet);
		if (wallet == null || !setup.isUsable()) {
			return null;
		}
		int pulls = wallet.countPulls(setup);
		request.setAttribute("pullsAvailable", pulls);
		return pulls;
	}

	/** 화면용 퍼센트(소수 둘째 자리). 100 이 아닌데 반올림해서 100 으로 보이지 않게 내림한다. */
	public static String percentText(double percent) {
		return BigDecimal.valueOf(percent).setScale(2, percent > 99 ? RoundingMode.DOWN : RoundingMode.HALF_UP)
				.stripTrailingZeros().toPlainString();
	}

	/** 확률이 거의 100% 가 되는 곳(또는 입력한 횟수)까지를 일정한 간격으로 그린다. */
	private static void chart(HttpServletRequest request, ProbabilityService.Curve curve, Integer count) {
		Integer almost = curve.pullsFor(99.9);
		int end = almost == null ? 300 : almost;
		end = Math.max(10, Math.max(end, count == null ? 0 : count));
		int step = Math.max(1, (int) Math.ceil(end / (double) CHART_POINTS));
		StringBuilder labels = new StringBuilder();
		StringBuilder values = new StringBuilder();
		for (int n = 0; n < end + step; n += step) {
			int x = Math.min(n, ProbabilityService.MAX_PULLS);
			labels.append(labels.length() == 0 ? "" : ",").append(x);
			values.append(values.length() == 0 ? "" : ",").append(percentText(curve.percent(x)));
		}
		request.setAttribute("chartLabels", labels.toString());
		request.setAttribute("chartValues", values.toString());
	}

	private static long pickGame(List<GameVO> games, String raw) {
		Long id = Params.toLong(raw);
		if (id != null) {
			for (GameVO game : games) {
				if (game.getId() == id) {
					return id;
				}
			}
		}
		return games.get(0).getId();
	}

	private static String fail(HttpServletRequest request, String error) {
		request.setAttribute("formError", error);
		return VIEW;
	}
}
