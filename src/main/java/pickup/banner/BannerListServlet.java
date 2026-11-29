package pickup.banner;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.web.Params;
import pickup.game.Game;
import pickup.game.Server;

/**
 * 게임·배너 선택(F-07)과 배너 목록 조회(F-59).
 * 파라미터: game, server, type, q(배너·캐릭터 이름), period(CURRENT/UPCOMING/ENDED), page
 */
@WebServlet("/banners")
public class BannerListServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final int KEYWORD_MAX = 50;

	private final transient BannerService bannerService = new PickupBannerService();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		request.setAttribute("pageTitle", "배너 목록");

		List<Game> games = bannerService.getGames();
		request.setAttribute("games", games);
		if (games.isEmpty()) {
			forward(request, response);
			return;
		}

		Game game = pick(games, Params.toLong(request.getParameter("game")));
		List<Server> servers = bannerService.getServers(game.getId());
		List<BannerType> types = bannerService.getBannerTypes(game.getId());
		request.setAttribute("game", game);
		request.setAttribute("servers", servers);
		request.setAttribute("types", types);
		if (servers.isEmpty()) {
			forward(request, response);
			return;
		}

		Server server = pickServer(servers, Params.toLong(request.getParameter("server")));
		request.setAttribute("server", server);

		BannerSearch search = new BannerSearch();
		search.setGameId(game.getId());
		search.setServerId(server.getId());
		Long typeId = Params.toLong(request.getParameter("type"));
		if (typeId != null && types.stream().anyMatch(t -> t.getId() == typeId)) {
			search.setTypeId(typeId);
		}
		search.setKeyword(Params.trimToNull(request.getParameter("q"), KEYWORD_MAX));
		search.setPeriod(Params.toEnum(BannerSummary.Period.class, request.getParameter("period")));
		Integer page = Params.toInt(request.getParameter("page"));
		if (page != null) {
			search.setPage(page);
		}
		request.setAttribute("search", search);
		request.setAttribute("periods", BannerSummary.Period.values());
		request.setAttribute("result", bannerService.searchBanners(search));
		forward(request, response);
	}

	private static Game pick(List<Game> games, Long id) {
		if (id != null) {
			for (Game game : games) {
				if (game.getId() == id) {
					return game;
				}
			}
		}
		return games.get(0);
	}

	/** 고른 서버가 없으면 기준 서버(목록의 첫 번째) */
	private static Server pickServer(List<Server> servers, Long id) {
		if (id != null) {
			for (Server server : servers) {
				if (server.getId() == id) {
					return server;
				}
			}
		}
		return servers.get(0);
	}

	private static void forward(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		request.getRequestDispatcher("/WEB-INF/views/banner/list.jsp").forward(request, response);
	}
}
