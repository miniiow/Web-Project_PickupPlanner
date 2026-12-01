package pickup.image.admin;

import java.io.InputStream;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;

/**
 * 이미지 올리기(F-54). POST /admin/image/upload.do (multipart: game, type, id 또는 name, file)
 * 파일 형식과 크기(5MB)는 서비스에서 확인한다.
 */
public class AdminImageUploadController implements Controller {

	private final ImageService service = new PickupImageService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws Exception {
		Long gameId = Params.toLong(request.getParameter("game"));
		if (gameId == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return null;
		}
		Part part = request.getPart("file");
		byte[] bytes = null;
		if (part != null && part.getSize() > 0) {
			try (InputStream in = part.getInputStream()) {
				bytes = in.readAllBytes();
			}
		}
		ImageService.Result result = service.upload(gameId, request.getParameter("type"),
				request.getParameter("id"), request.getParameter("name"), bytes);
		AdminFlash.set(request, result.message(), !result.ok());
		return AdminImageListController.back(gameId);
	}
}
