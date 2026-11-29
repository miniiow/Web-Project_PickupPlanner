package pickup.image;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** 이미지 폴더의 파일을 내보낸다. /images/{상대 경로}. 없으면 404 (화면은 기본 이미지로 바꾼다, UI-006) */
@WebServlet("/images/*")
public class ImageServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
		String relative = request.getPathInfo() == null ? null : request.getPathInfo().substring(1);
		Path path = ImageStore.resolve(relative);
		if (path == null || !Files.isRegularFile(path)) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		response.setContentType(ImageStore.contentType(relative));
		response.setHeader("X-Content-Type-Options", "nosniff");
		// 파일 이름에 무작위 값이 들어 있어 내용이 바뀌면 이름도 바뀐다.
		response.setHeader("Cache-Control", "public, max-age=604800");
		response.setContentLengthLong(Files.size(path));
		Files.copy(path, response.getOutputStream());
	}
}
