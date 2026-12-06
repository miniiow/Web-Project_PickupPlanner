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

/**
 * 캐릭터 이미지·재화 아이콘·배너 그림 한꺼번에 가져오기.
 * POST /admin/image/bulk.do (game, type=character|currency|banner, onlyMissing=Y, limit 은 캐릭터만)
 */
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
		boolean onlyMissing = "Y".equals(request.getParameter("onlyMissing"));
		ImageService.Result result;
		if (game == null) {
			result = new ImageService.Result(false, "게임을 찾을 수 없습니다.");
		} else if ("currency".equals(request.getParameter("type"))) {
			result = service.importCurrencyImages(request.getServletContext(), game, onlyMissing);
		} else if ("banner".equals(request.getParameter("type"))) {
			result = service.importBannerImages(request.getServletContext(), game);
		} else {
			result = service.importCharacterImages(request.getServletContext(), game, onlyMissing,
					Params.toInt(request.getParameter("limit")));
		}
		AdminFlash.set(request, result.message(), !result.ok());
		return AdminImageListController.back(gameId);
	}
}
