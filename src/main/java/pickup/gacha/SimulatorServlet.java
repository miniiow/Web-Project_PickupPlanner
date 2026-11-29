package pickup.gacha;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.common.web.Params;
import pickup.gacha.engine.BannerProgress;
import pickup.gacha.engine.GachaEngine;
import pickup.gacha.engine.GachaState;
import pickup.gacha.engine.PullResult;
import pickup.gacha.engine.Wallet;
import pickup.game.Currency;
import pickup.game.CurrencySetup;

/**
 * 가챠 시뮬레이터(F-08~F-14). 비회원의 상태는 세션에 둔다(F-15).
 * <ul>
 * <li>GET /simulator?banner=ID : 화면</li>
 * <li>POST /simulator (banner, action) : 처리 후 GET 으로 다시 보낸다.
 * action = pull1, pull10, reset, mode(mode=FREE|WALLET), wallet(cur_재화ID), start(miss, pulls, obtained)</li>
 * </ul>
 */
@WebServlet("/simulator")
public class SimulatorServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final String STATE = "gachaState";
	public static final String WALLETS = "wallets";
	public static final String MODE = "pullMode";
	private static final String LAST_RESULTS = "lastPullResults";
	public static final String FLASH = "simulatorFlash";

	public static final String MODE_FREE = "FREE";
	public static final String MODE_WALLET = "WALLET";

	/** 재화 입력의 최대값(Sec-005) */
	private static final long MAX_AMOUNT = 1_000_000_000L;

	private final transient SimulatorService simulatorService = new PickupSimulatorService();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		Long bannerId = Params.toLong(request.getParameter("banner"));
		SimBanner banner = bannerId == null ? null : simulatorService.loadBanner(bannerId);
		if (banner == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		HttpSession session = request.getSession();
		GachaState state = state(session);
		BannerProgress progress = state.progress(bannerId);
		long gameId = banner.getDetail().getGameId();
		CurrencySetup setup = simulatorService.getCurrencySetup(gameId);
		Wallet wallet = wallets(session).get(gameId);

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

		request.setAttribute("mode", mode(session));
		request.setAttribute("currencySetup", setup);
		request.setAttribute("wallet", wallet);
		if (wallet != null && setup.isUsable()) {
			request.setAttribute("pullsAvailable", wallet.countPulls(setup));
		}

		request.setAttribute("lastResults", lastResults(session).get(bannerId));
		request.setAttribute("flash", session.getAttribute(FLASH));
		session.removeAttribute(FLASH);
		request.getRequestDispatcher("/WEB-INF/views/simulator/simulator.jsp").forward(request, response);
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		Long bannerId = Params.toLong(request.getParameter("banner"));
		SimBanner banner = bannerId == null ? null : simulatorService.loadBanner(bannerId);
		if (banner == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		HttpSession session = request.getSession();
		GachaState state = state(session);
		String action = request.getParameter("action");
		String flash = null;

		if ("reset".equals(action)) {
			flash = reset(banner, state, session);
		} else if ("pull1".equals(action) || "pull10".equals(action)) {
			flash = pull(banner, state, session, "pull10".equals(action) ? 10 : 1);
		} else if ("mode".equals(action)) {
			String mode = request.getParameter("mode");
			session.setAttribute(MODE, MODE_WALLET.equals(mode) ? MODE_WALLET : MODE_FREE);
		} else if ("wallet".equals(action)) {
			flash = saveWallet(request, banner, session);
		} else if ("start".equals(action)) {
			flash = applyStart(request, banner, state);
		}

		if (flash != null) {
			session.setAttribute(FLASH, flash);
		}
		// 세션 안의 객체를 바꿨으므로 다시 넣어 세션 저장에도 반영되게 한다.
		session.setAttribute(STATE, state);
		response.sendRedirect(request.getContextPath() + "/simulator?banner=" + bannerId);
	}

	private String reset(SimBanner banner, GachaState state, HttpSession session) {
		long bannerId = banner.getDetail().getId();
		if (banner.getRule() != null) {
			synchronized (state) {
				state.resetBanner(banner.getRule(), bannerId);
			}
		}
		lastResults(session).remove(bannerId);
		return banner.getRule() != null && banner.getRule().isGroupScope()
				? "이 배너의 진행을 지웠습니다. 천장 횟수는 같은 묶음의 배너와 함께 쓰므로 그대로 둡니다."
				: "이 배너의 진행과 천장 횟수를 지웠습니다.";
	}

	/** F-08, F-09. 내 재화로 뽑기이면 재화를 먼저 낸다(F-14). */
	private String pull(SimBanner banner, GachaState state, HttpSession session, int times) {
		if (!banner.isPullable()) {
			return banner.getProblem();
		}
		if (MODE_WALLET.equals(mode(session))) {
			long gameId = banner.getDetail().getGameId();
			CurrencySetup setup = simulatorService.getCurrencySetup(gameId);
			Wallet wallet = wallets(session).get(gameId);
			if (!setup.isUsable()) {
				return "이 게임은 뽑기 비용이 등록되지 않아 내 재화로 뽑을 수 없습니다.";
			}
			if (wallet == null) {
				return "먼저 보유 재화를 입력해 주세요.";
			}
			synchronized (wallet) {
				if (!wallet.pay(setup, times)) {
					return "재화가 부족합니다. 지금 재화로 " + wallet.countPulls(setup) + "회 뽑을 수 있습니다.";
				}
			}
			session.setAttribute(WALLETS, wallets(session));
		}
		List<PullResult> results = simulatorService.pull(banner, state, times);
		lastResults(session).put(banner.getDetail().getId(), results);
		session.setAttribute(LAST_RESULTS, lastResults(session));
		return null;
	}

	/** 보유 재화 입력(F-14). 0 이상의 정수만 받는다(Sec-005). */
	private String saveWallet(HttpServletRequest request, SimBanner banner, HttpSession session) {
		long gameId = banner.getDetail().getGameId();
		CurrencySetup setup = simulatorService.getCurrencySetup(gameId);
		Wallet wallet = new Wallet();
		for (Currency currency : setup.getCurrencies()) {
			String raw = request.getParameter("cur_" + currency.getId());
			if (raw == null || raw.isBlank()) {
				wallet.setBalance(currency.getId(), 0); // 입력하지 않은 재화는 0
				continue;
			}
			Long amount = Params.toLong(raw.replace(",", ""));
			if (amount == null || amount < 0 || amount > MAX_AMOUNT) {
				return currency.getName() + " 수량은 0부터 " + MAX_AMOUNT + "까지의 정수로 입력해 주세요.";
			}
			wallet.setBalance(currency.getId(), amount);
		}
		HashMap<Long, Wallet> wallets = wallets(session);
		wallets.put(gameId, wallet);
		session.setAttribute(WALLETS, wallets);
		session.setAttribute(MODE, MODE_WALLET);
		return "보유 재화를 저장했습니다.";
	}

	/** 시작 상태 설정(F-12) */
	private String applyStart(HttpServletRequest request, SimBanner banner, GachaState state) {
		Set<Long> obtained = new HashSet<>();
		String[] values = request.getParameterValues("obtained");
		if (values != null) {
			for (String value : values) {
				Long id = Params.toLong(value);
				if (id == null) {
					return "얻은 픽업 캐릭터 값이 올바르지 않습니다.";
				}
				obtained.add(id);
			}
		}
		String problem = simulatorService.applyStart(banner, state,
				Params.toInt(request.getParameter("miss")), Params.toInt(request.getParameter("pulls")), obtained);
		if (problem != null) {
			return problem;
		}
		lastResults(request.getSession()).remove(banner.getDetail().getId());
		return "시작 상태를 적용했습니다.";
	}

	private static String mode(HttpSession session) {
		Object mode = session.getAttribute(MODE);
		return mode == null ? MODE_FREE : mode.toString();
	}

	private static GachaState state(HttpSession session) {
		synchronized (session) {
			GachaState state = (GachaState) session.getAttribute(STATE);
			if (state == null) {
				state = new GachaState();
				session.setAttribute(STATE, state);
			}
			return state;
		}
	}

	@SuppressWarnings("unchecked")
	public static HashMap<Long, Wallet> wallets(HttpSession session) {
		synchronized (session) {
			HashMap<Long, Wallet> map = (HashMap<Long, Wallet>) session.getAttribute(WALLETS);
			if (map == null) {
				map = new HashMap<>();
				session.setAttribute(WALLETS, map);
			}
			return map;
		}
	}

	@SuppressWarnings("unchecked")
	private static HashMap<Long, List<PullResult>> lastResults(HttpSession session) {
		synchronized (session) {
			HashMap<Long, List<PullResult>> map = (HashMap<Long, List<PullResult>>) session.getAttribute(LAST_RESULTS);
			if (map == null) {
				map = new HashMap<>();
				session.setAttribute(LAST_RESULTS, map);
			}
			return map;
		}
	}
}
