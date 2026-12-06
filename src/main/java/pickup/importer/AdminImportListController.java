package pickup.importer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.game.GameVO;
import pickup.game.ServerVO;

/**
 * 게임 데이터 가져오기 화면: 최근 실행 기록과 확인 대기 목록(F-52). GET /admin/import/list.do?game=
 * 처리: /admin/import/run.do (F-50, F-51), apply.do · exclude.do (F-53)
 */
public class AdminImportListController implements Controller {

	private final BannerService bannerService = new PickupBannerService();
	private final ImportService importService = new PickupImportService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		request.setAttribute("pageTitle", "데이터 가져오기");
		List<GameVO> games = bannerService.getGames();
		request.setAttribute("games", games);
		if (!games.isEmpty()) {
			Long gameId = Params.toLong(request.getParameter("game"));
			GameVO game = games.stream().filter(g -> gameId != null && g.getId() == gameId).findFirst().orElse(games.get(0));
			Map<Long, String> serverCodes = new HashMap<>();
			for (ServerVO s : bannerService.getServers(game.getId())) {
				serverCodes.put(s.getId(), s.getCode());
			}
			List<ImportItemView> characters = new ArrayList<>();
			List<ImportItemView> banners = new ArrayList<>();
			List<ImportItemView> events = new ArrayList<>();
			for (ImportDao.ItemRow row : importService.getWaitingItems(game.getId())) {
				ImportItemView view = new ImportItemView(row, serverCodes);
				(view.isBanner() ? banners : view.isEvent() ? events : characters).add(view);
			}
			events.sort((a, b) -> {
				int s = a.getServerCode().compareTo(b.getServerCode());
				return s != 0 ? s : a.getPeriod().compareTo(b.getPeriod());
			});
			banners.sort((a, b) -> {
				int s = a.getServerCode().compareTo(b.getServerCode());
				return s != 0 ? s : a.getPeriod().compareTo(b.getPeriod());
			});
			request.setAttribute("game", game);
			request.setAttribute("batches", importService.getRecentBatches(game.getId()));
			request.setAttribute("characterItems", characters);
			request.setAttribute("bannerItems", banners);
			request.setAttribute("eventItems", events);
			request.setAttribute("fileKeys", ImportService.FILE_KEYS);
		}
		AdminFlash.moveToRequest(request);
		return "/WEB-INF/views/admin/imports.jsp";
	}
}
