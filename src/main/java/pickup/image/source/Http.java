package pickup.image.source;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** 공지 글(JSON, HTML) 받기. https 만 쓴다. */
final class Http {

	private static final HttpClient CLIENT = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(10))
			.followRedirects(HttpClient.Redirect.NORMAL)
			.build();

	private Http() {
	}

	static String get(String url) throws IOException {
		if (!url.startsWith("https://")) {
			throw new IOException("https 주소가 아닙니다: " + url);
		}
		try {
			HttpRequest request = HttpRequest.newBuilder(URI.create(url))
					.timeout(Duration.ofSeconds(30))
					.header("User-Agent", "PickupPlanner-Image")
					.GET().build();
			HttpResponse<String> response = CLIENT.send(request,
					HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
			if (response.statusCode() != 200) {
				throw new IOException("응답 " + response.statusCode() + ": " + url);
			}
			return response.body();
		} catch (IllegalArgumentException e) {
			throw new IOException("주소가 올바르지 않습니다: " + url, e);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException("받기가 중단되었습니다.", e);
		}
	}
}
