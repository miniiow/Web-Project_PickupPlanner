package pickup.game.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;

/** 게임 등록·수정(F-41). POST /admin/game/save.do (game: 수정할 게임, 없으면 새 게임) */
public class AdminGameSaveController implements Controller {

	private final GameSettingService service = new PickupGameSettingService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		Long gameId = Params.toLong(request.getParameter("game"));
		GameSettingService.Result result = service.saveGame(gameId, request::getParameter);
		if (result.ok()) {
			gameId = result.id();
		}
		AdminFlash.set(request, result.message(), !result.ok());
		return AdminGameListController.back(gameId, null);
	}
}
