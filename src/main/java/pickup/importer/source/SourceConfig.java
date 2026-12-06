package pickup.importer.source;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

import jakarta.servlet.ServletContext;

/** /WEB-INF/import/{game.code}.properties 의 가져오기 설정 */
public class SourceConfig {

	private final Properties props;

	private SourceConfig(Properties props) {
		this.props = props;
	}

	/** 설정 파일이 없으면 null (그 게임은 자동 가져오기를 하지 않는다) */
	public static SourceConfig load(ServletContext context, String gameCode) throws IOException {
		if (gameCode == null || !gameCode.matches("[A-Za-z0-9_-]+")) {
			return null;
		}
		try (InputStream in = context.getResourceAsStream("/WEB-INF/import/" + gameCode + ".properties")) {
			if (in == null) {
				return null;
			}
			Properties props = new Properties();
			try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
				props.load(reader);
			}
			return new SourceConfig(props);
		}
	}

	/** 테스트용 */
	public static SourceConfig of(Properties props) {
		return new SourceConfig(props);
	}

	public String getAdapter() {
		return props.getProperty("adapter", "");
	}

	public String url(String key) {
		return props.getProperty("url." + key);
	}

	/** 서버의 시간대. 설정이 없으면 서울 */
	public ZoneId zone(String serverCode) {
		String zone = props.getProperty("server." + serverCode + ".zone");
		return zone == null ? ZoneId.of("Asia/Seoul") : ZoneId.of(zone);
	}

	/** 공개 데이터의 배너 종류 → banner_type.code */
	public Map<String, String> typeMap() {
		Map<String, String> map = new LinkedHashMap<>();
		for (String name : props.stringPropertyNames()) {
			if (name.startsWith("type.")) {
				map.put(name.substring("type.".length()), props.getProperty(name).trim());
			}
		}
		return map;
	}

	/**
	 * 이미지 주소 틀 목록(image.{kind}.url.1, .2 …). {id} 자리에 외부 ID 가 들어간다. 없으면 빈 목록.
	 *
	 * @param kind character, currency
	 */
	public java.util.List<String> imageUrls(String kind) {
		java.util.List<String> urls = new java.util.ArrayList<>();
		for (int i = 1; i <= 20; i++) {
			String url = props.getProperty("image." + kind + ".url." + i);
			if (url != null && !url.isBlank()) {
				urls.add(url.trim());
			}
		}
		return urls;
	}

	/** 주소 틀의 {id} 에 넣을 파일 이름(image.{kind}.file.{외부 ID}). 적지 않았으면 외부 ID 그대로 */
	public String imageFile(String kind, String externalId) {
		String file = props.getProperty("image." + kind + ".file." + externalId);
		return file == null || file.isBlank() ? externalId : file.trim();
	}

	/** 설정 값. 없거나 비어 있으면 null */
	public String get(String key) {
		String value = props.getProperty(key);
		return value == null || value.isBlank() ? null : value.trim();
	}

	/** 계정 연동 도우미 주소(F-56). 없으면 null (그 게임은 연동하지 않는다) */
	public String linkUrl() {
		String url = props.getProperty("link.url");
		return url == null || url.isBlank() ? null : url.trim();
	}

	/** 연동 도우미에 넘길 서버 이름(명일방주 한국: kr) */
	public String linkServer() {
		return props.getProperty("link.server", "").trim();
	}

	/** 다른 서버 이벤트 일정 + 이 일수 = 기준 서버 예상 일정. 설정이 없으면 0(만들지 않음) */
	public int eventLeadDays() {
		try {
			return Integer.parseInt(props.getProperty("event.leadDays", "0").trim());
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	public int sinceDays() {
		try {
			return Integer.parseInt(props.getProperty("sinceDays", "400").trim());
		} catch (NumberFormatException e) {
			return 400;
		}
	}
}
