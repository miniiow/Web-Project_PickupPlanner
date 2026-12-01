package pickup.game.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;

/**
 * 게임 설정 한 줄 지우기(F-42). POST /admin/game/settingDelete.do (game, section, id)
 * 쓰는 중인 값이면 FK 오류를 안내 문구로 바꿔 보여 준다.
 */
public class AdminSettingDeleteController implements Controller {

	private final GameSettingService service = new PickupGameSettingService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		Long gameId = Params.toLong(request.getParameter("game"));
		String section = request.getParameter("section");
		GameSettingService.Result result;
		if (gameId == null || service.getGame(gameId) == null) {
			result = new GameSettingService.Result(false, "게임을 골라 주세요.", null);
		} else {
			result = service.deleteSetting(gameId, section == null ? "" : section,
					Params.toLong(request.getParameter("id")));
		}
		AdminFlash.set(request, result.message(), !result.ok());
		return AdminGameListController.back(gameId, section);
	}
}
