package pickup.game.admin;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.game.admin.SettingRows.GameRow;

/**
 * 게임 목록(F-41)과 게임 설정(F-42) 화면. GET /admin/game/list.do : 게임 목록, ?id= : 그 게임의 설정
 * 처리: /admin/game/save.do (게임), /admin/game/settingSave.do · settingDelete.do (서버·등급·재화·환산·비용·배너 종류)
 */
public class AdminGameListController implements Controller {

	private final GameSettingService service = new PickupGameSettingService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		request.setAttribute("pageTitle", "게임 설정");
		request.setAttribute("games", service.getGames());
		Long id = Params.toLong(request.getParameter("id"));
		if (id != null) {
			GameRow game = service.getGame(id);
			if (game == null) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND);
				return null;
			}
			request.setAttribute("game", game);
			request.setAttribute("servers", service.getServers(id));
			request.setAttribute("rarities", service.getRarities(id));
			request.setAttribute("rarityWarning", service.checkRarities(id));
			request.setAttribute("currencies", service.getCurrencies(id));
			request.setAttribute("exchanges", service.getExchanges(id));
			request.setAttribute("costs", service.getCosts(id));
			request.setAttribute("types", service.getTypes(id));
			request.setAttribute("rules", service.getRuleOptions(id));
			request.setAttribute("poolCodes", service.getPoolCodes(id));
		}
		AdminFlash.moveToRequest(request);
		return "/WEB-INF/views/admin/games.jsp";
	}

	/** 처리 뒤 돌아갈 주소. 게임이 있으면 그 설정 화면의 해당 칸으로 */
	static String back(Long gameId, String section) {
		return "redirect:/admin/game/list.do" + (gameId == null ? "" : "?id=" + gameId)
				+ (section == null || section.isEmpty() ? "" : "#" + section);
	}
}
