package pickup.image;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;

/**
 * 이미지 폴더의 파일을 내보낸다. GET /image/view.do?path={상대 경로}
 * 없으면 404 (화면은 기본 이미지로 바꾼다, UI-006). 응답을 직접 보내므로 null 을 돌려준다.
 */
public class ImageViewController implements Controller {

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		String relative = request.getParameter("path");
		Path path = ImageStore.resolve(relative);
		if (path == null || !Files.isRegularFile(path)) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return null;
		}
		response.setContentType(ImageStore.contentType(relative));
		response.setHeader("X-Content-Type-Options", "nosniff");
		// 파일 이름에 무작위 값이 들어 있어 내용이 바뀌면 이름도 바뀐다.
		response.setHeader("Cache-Control", "public, max-age=604800");
		response.setContentLengthLong(Files.size(path));
		Files.copy(path, response.getOutputStream());
		return null;
	}
}
