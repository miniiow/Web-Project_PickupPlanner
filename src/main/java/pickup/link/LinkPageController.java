package pickup.link;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.banner.BannerDetailVO;
import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.common.framework.Controller;
import pickup.common.web.Params;
import pickup.game.GameVO;

/**
 * 계정 연동 컨트롤러의 공통 부분: 돌아갈 배너·게임 찾기, 연동 화면(link.jsp)에 값 넣기.
 * 이메일과 인증 코드는 세션에 두지 않는다. 두 번째 단계에서는 화면의 hidden 값으로 이메일을 다시 받는다.
 */
public abstract class LinkPageController implements Controller {

	static final String CONSENT = "linkConsent";
	private static final String VIEW = "/WEB-INF/views/link/link.jsp";

	protected final BannerService bannerService = new PickupBannerService();
	protected final LinkService linkService = new PickupLinkService();

	/** 돌아갈 배너와 그 게임 */
	protected record Context(GameVO game, Long bannerId) {
	}

	/** 배너가 있으면 그 게임, 없으면 game 파라미터나 첫 게임. 게임이 하나도 없으면 null */
	protected Context context(HttpServletRequest request) {
		List<GameVO> games = bannerService.getGames();
		if (games.isEmpty()) {
			return null;
		}
		Long bannerId = Params.toLong(request.getParameter("banner"));
		Long gameId = Params.toLong(request.getParameter("game"));
		if (bannerId != null) {
			BannerDetailVO banner = bannerService.getBannerDetail(bannerId);
			if (banner == null) {
				bannerId = null;
			} else {
				gameId = banner.getGameId();
			}
		}
		Long target = gameId;
		GameVO game = games.stream().filter(g -> target != null && g.getId() == target).findFirst().orElse(games.get(0));
		return new Context(game, bannerId);
	}

	/** 확률 계산 화면에서 왔으면 거기로 돌아간다. */
	protected static boolean fromProbability(HttpServletRequest request) {
		return "probability".equals(request.getParameter("from"));
	}

	protected static boolean consented(HttpSession session) {
		return Boolean.TRUE.equals(session.getAttribute(CONSENT));
	}

	/**
	 * 연동 화면에 값을 넣고 JSP 경로를 돌려준다. 게임이 없으면 404 를 보내고 null.
	 *
	 * @param email 인증 코드를 보낸 이메일(두 번째 단계를 보일 때만)
	 */
	protected String show(HttpServletRequest request, HttpServletResponse response, String message, String email,
			boolean error) throws IOException {
		Context ctx = context(request);
		if (ctx == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return null;
		}
		request.setAttribute("pageTitle", "게임 계정 연동 (실험적)");
		request.setAttribute("game", ctx.game());
		request.setAttribute("bannerId", ctx.bannerId());
		request.setAttribute("consented", consented(request.getSession()));
		request.setAttribute("available", linkService.setup(request.getServletContext(), ctx.game()) != null);
		request.setAttribute("linkMessage", message);
		request.setAttribute("linkError", error);
		request.setAttribute("codeSentTo", email);
		request.setAttribute("fromProbability", fromProbability(request));
		return VIEW;
	}
}
