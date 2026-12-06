package pickup.image.admin;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.game.GameVO;

/**
 * 이미지 등록 화면(F-54). GET /admin/image/list.do?game=
 * 처리: /admin/image/upload.do, remove.do, bulk.do
 */
public class AdminImageListController implements Controller {

	private final ImageService service = new PickupImageService();
	private final BannerService bannerService = new PickupBannerService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		request.setAttribute("pageTitle", "이미지 등록");
		List<GameVO> games = bannerService.getGames();
		request.setAttribute("games", games);
		if (!games.isEmpty()) {
			Long gameId = Params.toLong(request.getParameter("game"));
			GameVO game = games.stream().filter(g -> gameId != null && g.getId() == gameId).findFirst().orElse(games.get(0));
			request.setAttribute("game", game);
			request.setAttribute("images", service.getImages(game.getId()));
			request.setAttribute("banners", service.getBanners(game.getId()));
			request.setAttribute("currencies", service.getCurrencies(game.getId()));
			request.setAttribute("characterNames", service.getCharacterNames(game.getId()));
			request.setAttribute("characterCount", service.countCharacters(game.getId()));
			request.setAttribute("characterImageCount", service.countCharactersWithImage(game.getId()));
			request.setAttribute("imageSources",
					service.getImageSources(request.getServletContext(), game, "character"));
			request.setAttribute("bannerArt", service.hasBannerArtSource(request.getServletContext(), game));
			request.setAttribute("currencyImageSources",
					service.getImageSources(request.getServletContext(), game, "currency"));
			request.setAttribute("imageDir", service.getImageDir());
		}
		AdminFlash.moveToRequest(request);
		return "/WEB-INF/views/admin/images.jsp";
	}

	/** 처리 뒤 돌아갈 주소 */
	static String back(long gameId) {
		return "redirect:/admin/image/list.do?game=" + gameId;
	}
}
