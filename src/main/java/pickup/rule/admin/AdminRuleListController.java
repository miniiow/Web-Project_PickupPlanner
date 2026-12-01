package pickup.rule.admin;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.game.GameVO;

/** 확률·천장 규칙 목록(F-45). GET /admin/rule/list.do?game= */
public class AdminRuleListController implements Controller {

	private final RuleService service = new PickupRuleService();
	private final BannerService bannerService = new PickupBannerService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		AdminFlash.moveToRequest(request);
		request.setAttribute("pageTitle", "규칙 관리");
		List<GameVO> games = bannerService.getGames();
		request.setAttribute("games", games);
		if (!games.isEmpty()) {
			Long gameId = Params.toLong(request.getParameter("game"));
			GameVO game = games.stream().filter(g -> gameId != null && g.getId() == gameId).findFirst().orElse(games.get(0));
			request.setAttribute("game", game);
			request.setAttribute("rules", service.getRules(game.getId()));
		}
		return "/WEB-INF/views/admin/rule-list.jsp";
	}
}
