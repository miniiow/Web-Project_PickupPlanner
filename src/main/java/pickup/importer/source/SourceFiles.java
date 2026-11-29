package pickup.importer.source;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * 공개 데이터 파일을 가져온다. 관리자가 올린 파일(F-50)이 있으면 그것을 쓰고, 없으면 설정의 주소에서 받는다(F-51).
 * 받은 파일은 한 번 가져오기 동안 다시 쓰도록 기억한다.
 */
public class SourceFiles {

	private static final long MAX_BYTES = 80L * 1024 * 1024;
	private static final HttpClient CLIENT = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(20))
			.followRedirects(HttpClient.Redirect.NORMAL)
			.build();

	private final SourceConfig config;
	private final Map<String, String> contents = new HashMap<>();
	private final Map<String, String> origins = new HashMap<>();

	public SourceFiles(SourceConfig config) {
		this.config = config;
	}

	/** 관리자가 올린 파일 내용을 먼저 넣어 둔다. */
	public void put(String key, String content, String origin) {
		contents.put(key, content);
		origins.put(key, origin);
	}

	/** key 의 파일 내용 */
	public String get(String key) throws IOException {
		String cached = contents.get(key);
		if (cached != null) {
			return cached;
		}
		String url = config.url(key);
		if (url == null || url.isBlank()) {
			throw new IOException(key + " 의 주소가 설정에 없습니다.");
		}
		String body = download(url);
		contents.put(key, body);
		origins.put(key, url);
		return body;
	}

	/** 실제로 쓴 파일과 그 출처(주소 또는 올린 파일 이름) */
	public Map<String, String> getOrigins() {
		return origins;
	}

	private static String download(String url) throws IOException {
		HttpRequest request = HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofSeconds(120))
				.header("User-Agent", "PickupPlanner-Importer")
				.header("Accept", "application/json")
				.GET().build();
		try {
			HttpResponse<InputStream> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofInputStream());
			try (InputStream in = response.body()) {
				if (response.statusCode() != 200) {
					throw new IOException(url + " 응답 코드 " + response.statusCode());
				}
				byte[] bytes = in.readNBytes((int) MAX_BYTES + 1);
				if (bytes.length > MAX_BYTES) {
					throw new IOException(url + " 파일이 너무 큽니다.");
				}
				return new String(bytes, StandardCharsets.UTF_8);
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException("내려받기가 중단되었습니다: " + url, e);
		} catch (IllegalArgumentException e) {
			throw new IOException("주소가 올바르지 않습니다: " + url, e);
		}
	}
}
