package pickup.game.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;

/**
 * 게임 설정 한 줄 추가·저장(F-42). POST /admin/game/settingSave.do
 * (game, section=server|rarity|currency|exchange|cost|type, 그 칸의 값)
 */
public class AdminSettingSaveController implements Controller {

	private final GameSettingService service = new PickupGameSettingService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		Long gameId = Params.toLong(request.getParameter("game"));
		String section = request.getParameter("section");
		GameSettingService.Result result;
		if (gameId == null || service.getGame(gameId) == null) {
			result = new GameSettingService.Result(false, "게임을 골라 주세요.", null);
		} else {
			result = service.saveSetting(gameId, section == null ? "" : section, request::getParameter);
		}
		AdminFlash.set(request, result.message(), !result.ok());
		return AdminGameListController.back(gameId, section);
	}
}
