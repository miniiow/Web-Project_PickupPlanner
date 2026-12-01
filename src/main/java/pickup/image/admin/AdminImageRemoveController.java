package pickup.image.admin;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;

/** 이미지 지우기(F-54). 파일도 지운다. POST /admin/image/remove.do (game, type, id) */
public class AdminImageRemoveController implements Controller {

	private final ImageService service = new PickupImageService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long gameId = Params.toLong(request.getParameter("game"));
		if (gameId == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return null;
		}
		Long id = Params.toLong(request.getParameter("id"));
		ImageService.Result result = id == null ? new ImageService.Result(false, "대상을 골라 주세요.")
				: service.remove(gameId, request.getParameter("type"), id);
		AdminFlash.set(request, result.message(), !result.ok());
		return AdminImageListController.back(gameId);
	}
}
