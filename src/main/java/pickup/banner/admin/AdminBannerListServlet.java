package pickup.banner.admin;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.game.Game;

/** 관리자 배너 목록. 파라미터: game, status, q, page */
@WebServlet("/admin/banners")
public class AdminBannerListServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final transient BannerService bannerService = new PickupBannerService();
	private final transient BannerAdminService adminService = new PickupBannerAdminService();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		request.setAttribute("pageTitle", "배너 관리");
		List<Game> games = bannerService.getGames();
		request.setAttribute("games", games);
		if (!games.isEmpty()) {
			Long gameId = Params.toLong(request.getParameter("game"));
			Game game = games.stream().filter(g -> gameId != null && g.getId() == gameId).findFirst()
					.orElse(games.get(0));
			String status = request.getParameter("status");
			if (status == null || !BannerForm.STATUSES.contains(status)) {
				status = null;
			}
			String keyword = Params.trimToNull(request.getParameter("q"), 50);
			Integer page = Params.toInt(request.getParameter("page"));
			request.setAttribute("game", game);
			request.setAttribute("status", status);
			request.setAttribute("keyword", keyword);
			request.setAttribute("statuses", BannerForm.STATUSES);
			request.setAttribute("result", adminService.searchBanners(game.getId(), status, keyword,
					page == null ? 1 : page));
		}
		AdminFlash.moveToRequest(request);
		request.getRequestDispatcher("/WEB-INF/views/admin/banner-list.jsp").forward(request, response);
	}
}
