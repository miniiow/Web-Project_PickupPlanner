package pickup.image.admin;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.game.Game;

/**
 * 이미지 등록(F-54). GET ?game= : 화면, POST action=upload (type, id 또는 name, file) | remove (type, id)
 */
@WebServlet("/admin/images")
// 크기 제한(5MB)은 서비스에서 안내하므로 여기서는 넉넉히 받는다.
@MultipartConfig(fileSizeThreshold = 256 * 1024, maxFileSize = 20L * 1024 * 1024, maxRequestSize = 21L * 1024 * 1024)
public class AdminImageServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final transient ImageService service = new PickupImageService();
	private final transient BannerService bannerService = new PickupBannerService();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		request.setAttribute("pageTitle", "이미지 등록");
		List<Game> games = bannerService.getGames();
		request.setAttribute("games", games);
		if (!games.isEmpty()) {
			Long gameId = Params.toLong(request.getParameter("game"));
			Game game = games.stream().filter(g -> gameId != null && g.getId() == gameId).findFirst().orElse(games.get(0));
			request.setAttribute("game", game);
			request.setAttribute("images", service.getImages(game.getId()));
			request.setAttribute("banners", service.getBanners(game.getId()));
			request.setAttribute("currencies", service.getCurrencies(game.getId()));
			request.setAttribute("characterNames", service.getCharacterNames(game.getId()));
			request.setAttribute("characterCount", service.countCharacters(game.getId()));
			request.setAttribute("characterImageCount", service.countCharactersWithImage(game.getId()));
			request.setAttribute("imageSources", service.getCharacterImageSources(getServletContext(), game));
			request.setAttribute("imageDir", service.getImageDir());
		}
		AdminFlash.moveToRequest(request);
		request.getRequestDispatcher("/WEB-INF/views/admin/images.jsp").forward(request, response);
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		Long gameId = Params.toLong(request.getParameter("game"));
		if (gameId == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}
		String action = request.getParameter("action");
		String type = request.getParameter("type");
		ImageService.Result result;
		if ("remove".equals(action)) {
			Long id = Params.toLong(request.getParameter("id"));
			result = id == null ? new ImageService.Result(false, "대상을 골라 주세요.")
					: service.remove(gameId, type, id);
		} else if ("upload".equals(action)) {
			Part part = request.getPart("file");
			byte[] bytes = null;
			if (part != null && part.getSize() > 0) {
				try (InputStream in = part.getInputStream()) {
					bytes = in.readAllBytes();
				}
			}
			result = service.upload(gameId, type, request.getParameter("id"), request.getParameter("name"), bytes);
		} else if ("bulk".equals(action)) {
			Game game = bannerService.getGames().stream().filter(g -> g.getId() == gameId).findFirst().orElse(null);
			result = game == null ? new ImageService.Result(false, "게임을 찾을 수 없습니다.")
					: service.importCharacterImages(getServletContext(), game, "Y".equals(request.getParameter("onlyMissing")),
							Params.toInt(request.getParameter("limit")));
		} else {
			result = new ImageService.Result(false, "요청 값이 올바르지 않습니다.");
		}
		AdminFlash.set(request, result.message(), !result.ok());
		response.sendRedirect(request.getContextPath() + "/admin/images?game=" + gameId);
	}
}
