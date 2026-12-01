package pickup.importer;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;

import pickup.common.web.AdminFlash;

/**
 * 가져오기 실행. POST /admin/import/run.do (multipart: game, 데이터 파일들)
 * 파일을 올리면 그 파일로(F-50), 안 올리면 설정의 주소에서 받아(F-51) DB 와 비교하고 확인 대기에 넣는다.
 */
public class AdminImportRunController extends ImportProcessController {

	@Override
	protected void process(HttpServletRequest request, long gameId, Long memberId) throws IOException, ServletException {
		Map<String, String> uploads = new LinkedHashMap<>();
		for (String key : ImportService.FILE_KEYS) {
			Part part = request.getPart(key);
			if (part != null && part.getSize() > 0) {
				try (InputStream in = part.getInputStream()) {
					uploads.put(key, new String(in.readAllBytes(), StandardCharsets.UTF_8));
				}
			}
		}
		ImportService.RunResult result = importService.run(request.getServletContext(), gameId, memberId, uploads);
		List<String> lines = new ArrayList<>();
		lines.add(result.message());
		lines.addAll(result.warnings());
		AdminFlash.set(request, String.join("\n", limit(lines)), !result.ok());
	}
}
