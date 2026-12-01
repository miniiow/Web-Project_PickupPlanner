package pickup.image.admin;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.game.GameVO;

/** 캐릭터 이미지 한꺼번에 가져오기. POST /admin/image/bulk.do (game, onlyMissing=Y, limit) */
public class AdminImageBulkController implements Controller {

	private final ImageService service = new PickupImageService();
	private final BannerService bannerService = new PickupBannerService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long gameId = Params.toLong(request.getParameter("game"));
		if (gameId == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return null;
		}
		GameVO game = bannerService.getGames().stream().filter(g -> g.getId() == gameId).findFirst().orElse(null);
		ImageService.Result result = game == null ? new ImageService.Result(false, "게임을 찾을 수 없습니다.")
				: service.importCharacterImages(request.getServletContext(), game,
						"Y".equals(request.getParameter("onlyMissing")), Params.toInt(request.getParameter("limit")));
		AdminFlash.set(request, result.message(), !result.ok());
		return AdminImageListController.back(gameId);
	}
}
