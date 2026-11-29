package pickup.link;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.banner.BannerDetail;
import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.common.web.Params;
import pickup.gacha.SimulatorServlet;
import pickup.gacha.engine.Wallet;
import pickup.game.Game;

/**
 * 비공식 연동 경고 확인(F-55)과 게임 계정 연동·재화 가져오기(F-56). 로그인 없이 쓸 수 있다(2026-11-29 결정).
 * GET /link?banner= (돌아갈 시뮬레이터 배너) 또는 ?game=
 * POST action=consent(agree=Y) | send(email) | fetch(email, code)
 * <p>
 * 이메일과 인증 코드는 세션에 두지 않는다. 두 번째 단계에서는 화면의 hidden 값으로 이메일을 다시 받는다.
 */
@WebServlet("/link")
public class LinkServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final String CONSENT = "linkConsent";
	private static final String LAST_SEND = "linkLastSend";
	private static final long SEND_INTERVAL_MS = 60_000;

	private final transient BannerService bannerService = new PickupBannerService();
	private final transient LinkService linkService = new PickupLinkService();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		show(request, response, null, null, false);
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		HttpSession session = request.getSession();
		String action = request.getParameter("action");
		Context ctx = context(request);
		if (ctx == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}

		if ("consent".equals(action)) {
			if ("Y".equals(request.getParameter("agree"))) {
				session.setAttribute(CONSENT, Boolean.TRUE);
				show(request, response, null, null, false);
			} else {
				show(request, response, "안내를 확인하고 체크해야 연동할 수 있습니다. 재화는 직접 입력해서 쓸 수 있습니다(F-57).", null, true);
			}
			return;
		}
		if (!Boolean.TRUE.equals(session.getAttribute(CONSENT))) {
			show(request, response, "먼저 실험적 기능 안내를 확인해 주세요.", null, true);
			return;
		}
		LinkService.Setup setup = linkService.setup(getServletContext(), ctx.game);
		if (setup == null) {
			show(request, response, "이 게임은 계정 연동 방법이 없습니다. 재화를 직접 입력해 주세요(F-57).", null, true);
			return;
		}
		String email = request.getParameter("email") == null ? "" : request.getParameter("email").trim();

		if ("send".equals(action)) {
			Long last = (Long) session.getAttribute(LAST_SEND);
			long now = System.currentTimeMillis();
			if (last != null && now - last < SEND_INTERVAL_MS) {
				show(request, response, "인증 코드는 1분에 한 번만 보낼 수 있습니다. 잠시 뒤에 다시 해 주세요.", email, true);
				return;
			}
			LinkService.Result result = linkService.sendCode(setup, email);
			if (result.ok()) {
				session.setAttribute(LAST_SEND, now);
			}
			show(request, response, result.message(), result.ok() ? email : null, !result.ok());
			return;
		}
		if ("fetch".equals(action)) {
			LinkService.Result result = linkService.fetch(setup, ctx.game.getId(), email,
					request.getParameter("code") == null ? null : request.getParameter("code").trim());
			if (!result.ok()) {
				show(request, response, result.message(), email, true);
				return;
			}
			// 가져온 재화를 내 재화로 뽑기(F-14)의 보유 재화에 채운다. 사용자가 고칠 수 있다(F-20 과 같은 방식).
			HashMap<Long, Wallet> wallets = SimulatorServlet.wallets(session);
			Wallet wallet = wallets.computeIfAbsent(ctx.game.getId(), id -> new Wallet());
			for (Map.Entry<Long, Long> e : result.balances().entrySet()) {
				wallet.setBalance(e.getKey(), e.getValue());
			}
			session.setAttribute(SimulatorServlet.WALLETS, wallets);
			session.setAttribute(SimulatorServlet.MODE, SimulatorServlet.MODE_WALLET);
			session.setAttribute(SimulatorServlet.FLASH, result.message());
			response.sendRedirect(request.getContextPath()
					+ (ctx.bannerId == null ? "/banners?game=" + ctx.game.getId() : "/simulator?banner=" + ctx.bannerId));
			return;
		}
		response.sendError(HttpServletResponse.SC_BAD_REQUEST);
	}

	private void show(HttpServletRequest request, HttpServletResponse response, String message, String email,
			boolean error) throws ServletException, IOException {
		Context ctx = context(request);
		if (ctx == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		HttpSession session = request.getSession();
		request.setAttribute("pageTitle", "게임 계정 연동 (실험적)");
		request.setAttribute("game", ctx.game);
		request.setAttribute("bannerId", ctx.bannerId);
		request.setAttribute("consented", Boolean.TRUE.equals(session.getAttribute(CONSENT)));
		request.setAttribute("available", linkService.setup(getServletContext(), ctx.game) != null);
		request.setAttribute("linkMessage", message);
		request.setAttribute("linkError", error);
		request.setAttribute("codeSentTo", email);
		request.getRequestDispatcher("/WEB-INF/views/link/link.jsp").forward(request, response);
	}

	private record Context(Game game, Long bannerId) {
	}

	/** 돌아갈 배너와 그 게임. 배너가 없으면 game 파라미터나 첫 게임 */
	private Context context(HttpServletRequest request) {
		List<Game> games = bannerService.getGames();
		if (games.isEmpty()) {
			return null;
		}
		Long bannerId = Params.toLong(request.getParameter("banner"));
		Long gameId = Params.toLong(request.getParameter("game"));
		if (bannerId != null) {
			BannerDetail banner = bannerService.getBannerDetail(bannerId);
			if (banner == null) {
				bannerId = null;
			} else {
				gameId = banner.getGameId();
			}
		}
		Long target = gameId;
		Game game = games.stream().filter(g -> target != null && g.getId() == target).findFirst().orElse(games.get(0));
		return new Context(game, bannerId);
	}
}
