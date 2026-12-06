package pickup.image.source;

import java.io.IOException;
import java.net.URI;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import pickup.common.util.Json;
import pickup.importer.source.SourceConfig;

/**
 * 한국 서버 게임 공지의 배너 그림. 공지 목록에는 지금 공지 중인 것만 있다.
 * 공지의 시작 월·일이 배너 시작일과 같고, 제목이 배너 종류에 정한 말이면 그 배너의 그림으로 본다.
 * <p>
 * 설정: image.banner.kr.meta(공지 목록 주소), image.banner.kr.server(서버 코드),
 * image.banner.kr.title.{배너 종류}(공지 제목, 쉼표로 구분)
 */
public class KrNoticeArtSource implements BannerArtSource {

	private static final Pattern IMG = Pattern.compile("<img[^>]+src=\"([^\"]+)\"");

	@Override
	public boolean isConfigured(SourceConfig config) {
		return config.get("image.banner.kr.meta") != null;
	}

	@Override
	public Map<Long, String> findUrls(SourceConfig config, List<Schedule> schedules) throws IOException {
		String meta = config.get("image.banner.kr.meta");
		String server = config.get("image.banner.kr.server");
		String host = URI.create(meta).getHost();
		Map<Long, String> found = new LinkedHashMap<>();
		Object parsed = Json.parse(Http.get(meta));
		for (Object entry : Json.list(Json.obj(parsed), "announceList")) {
			Map<String, Object> notice = Json.obj(entry);
			String title = Json.str(notice, "title");
			String page = Json.str(notice, "webUrl");
			Long month = Json.num(notice, "month");
			Long day = Json.num(notice, "day");
			if (title == null || page == null || month == null || day == null) {
				continue;
			}
			List<Schedule> matched = schedules.stream()
					.filter(s -> Objects.equals(s.serverCode(), server) && titles(config, s.typeCode())
							.contains(title.replace('\n', ' ').trim())
							&& s.startAt().getMonthValue() == month && s.startAt().getDayOfMonth() == day)
					.toList();
			// 같은 날 같은 제목에 맞는 배너가 둘 이상이면 어느 것인지 알 수 없다. 해가 다르면 가장 최근 것
			if (matched.isEmpty()) {
				continue;
			}
			int year = matched.stream().mapToInt(s -> s.startAt().getYear()).max().getAsInt();
			List<Long> ids = matched.stream().filter(s -> s.startAt().getYear() == year).map(Schedule::bannerId)
					.distinct().toList();
			if (ids.size() != 1 || !sameHost(page, host)) {
				continue;
			}
			Matcher img = IMG.matcher(Http.get(page));
			if (img.find() && sameHost(img.group(1), host)) {
				found.put(ids.get(0), img.group(1));
			}
		}
		return found;
	}

	private static List<String> titles(SourceConfig config, String typeCode) {
		String value = config.get("image.banner.kr.title." + typeCode);
		return value == null ? List.of() : Arrays.stream(value.split(",")).map(String::trim).toList();
	}

	private static boolean sameHost(String url, String host) {
		return url.startsWith("https://" + host + "/");
	}
}
