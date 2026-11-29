package pickup.game.admin;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.game.admin.SettingRows.GameRow;

/**
 * 게임 등록·수정(F-41)과 게임 설정(F-42).
 * GET /admin/games : 게임 목록, ?id= : 그 게임의 설정
 * POST action=game (게임 저장), save·delete (section=server|rarity|currency|exchange|cost|type)
 */
@WebServlet("/admin/games")
public class AdminGameServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final transient GameSettingService service = new PickupGameSettingService();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		request.setAttribute("pageTitle", "게임 설정");
		request.setAttribute("games", service.getGames());
		Long id = Params.toLong(request.getParameter("id"));
		if (id != null) {
			GameRow game = service.getGame(id);
			if (game == null) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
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
		request.getRequestDispatcher("/WEB-INF/views/admin/games.jsp").forward(request, response);
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long gameId = Params.toLong(request.getParameter("game"));
		String action = request.getParameter("action");
		String section = request.getParameter("section");
		GameSettingService.Result result;
		if ("game".equals(action)) {
			result = service.saveGame(gameId, request::getParameter);
			if (result.ok()) {
				gameId = result.id();
			}
		} else if (gameId == null || service.getGame(gameId) == null) {
			result = new GameSettingService.Result(false, "게임을 골라 주세요.", null);
		} else if ("save".equals(action)) {
			result = service.saveSetting(gameId, section == null ? "" : section, request::getParameter);
		} else if ("delete".equals(action)) {
			result = service.deleteSetting(gameId, section == null ? "" : section,
					Params.toLong(request.getParameter("id")));
		} else {
			result = new GameSettingService.Result(false, "요청 값이 올바르지 않습니다.", null);
		}
		AdminFlash.set(request, result.message(), !result.ok());
		String anchor = section == null ? "" : "#" + section;
		response.sendRedirect(request.getContextPath() + "/admin/games" + (gameId == null ? "" : "?id=" + gameId) + anchor);
	}
}
