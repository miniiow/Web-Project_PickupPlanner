package pickup.banner.admin;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.game.GameVO;

/** 관리자 배너 목록. GET /admin/banner/list.do. 파라미터: game, status, q, page */
public class AdminBannerListController implements Controller {

	private final BannerService bannerService = new PickupBannerService();
	private final BannerAdminService adminService = new PickupBannerAdminService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		request.setAttribute("pageTitle", "배너 관리");
		List<GameVO> games = bannerService.getGames();
		request.setAttribute("games", games);
		if (!games.isEmpty()) {
			Long gameId = Params.toLong(request.getParameter("game"));
			GameVO game = games.stream().filter(g -> gameId != null && g.getId() == gameId).findFirst()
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
		return "/WEB-INF/views/admin/banner-list.jsp";
	}
}
