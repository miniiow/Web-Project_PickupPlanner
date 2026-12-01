package pickup.banner;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.Params;
import pickup.game.GameVO;
import pickup.game.ServerVO;

/**
 * 게임·배너 선택(F-07)과 배너 목록 조회(F-59).
 * GET /banner/list.do. 파라미터: game, server, type, q(배너·캐릭터 이름), period(CURRENT/UPCOMING/ENDED), page
 */
public class BannerListController implements Controller {

	private static final String VIEW = "/WEB-INF/views/banner/list.jsp";
	private static final int KEYWORD_MAX = 50;

	private final BannerService bannerService = new PickupBannerService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		request.setAttribute("pageTitle", "배너 목록");

		List<GameVO> games = bannerService.getGames();
		request.setAttribute("games", games);
		if (games.isEmpty()) {
			return VIEW;
		}

		GameVO game = pick(games, Params.toLong(request.getParameter("game")));
		List<ServerVO> servers = bannerService.getServers(game.getId());
		List<BannerTypeVO> types = bannerService.getBannerTypes(game.getId());
		request.setAttribute("game", game);
		request.setAttribute("servers", servers);
		request.setAttribute("types", types);
		if (servers.isEmpty()) {
			return VIEW;
		}

		ServerVO server = pickServer(servers, Params.toLong(request.getParameter("server")));
		request.setAttribute("server", server);

		BannerSearchVO search = new BannerSearchVO();
		search.setGameId(game.getId());
		search.setServerId(server.getId());
		Long typeId = Params.toLong(request.getParameter("type"));
		if (typeId != null && types.stream().anyMatch(t -> t.getId() == typeId)) {
			search.setTypeId(typeId);
		}
		search.setKeyword(Params.trimToNull(request.getParameter("q"), KEYWORD_MAX));
		search.setPeriod(Params.toEnum(BannerSummaryVO.Period.class, request.getParameter("period")));
		Integer page = Params.toInt(request.getParameter("page"));
		if (page != null) {
			search.setPage(page);
		}
		request.setAttribute("search", search);
		request.setAttribute("periods", BannerSummaryVO.Period.values());
		request.setAttribute("result", bannerService.searchBanners(search));
		return VIEW;
	}

	private static GameVO pick(List<GameVO> games, Long id) {
		if (id != null) {
			for (GameVO game : games) {
				if (game.getId() == id) {
					return game;
				}
			}
		}
		return games.get(0);
	}

	/** 고른 서버가 없으면 기준 서버(목록의 첫 번째) */
	private static ServerVO pickServer(List<ServerVO> servers, Long id) {
		if (id != null) {
			for (ServerVO server : servers) {
				if (server.getId() == id) {
					return server;
				}
			}
		}
		return servers.get(0);
	}
}
