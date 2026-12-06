package pickup.image.source;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import pickup.common.util.Json;
import pickup.importer.source.SourceConfig;

/**
 * 중국 서버 공지 그림. 위키(PRTS)가 모아 둔 것을 쓴다(CC BY-NC-SA, 화면에 출처를 밝힌다).
 * 그림 문서의 중국 서버 시작 시각으로 맞춘다: 파일 이름이 배너 이름과 같으면 그것, 아니면 같은 날 시작한 하나.
 * <p>
 * 설정: image.banner.cn.api, image.banner.cn.server(서버 코드), image.banner.cn.exclude(뺄 파일 이름 앞말),
 * image.banner.cn.rotation(표준 배너 그림의 파일 이름 앞말), image.banner.cn.rotationType(표준 배너 종류 코드)
 */
public class PrtsArtSource implements BannerArtSource {

	/** 한 번에 물을 수 있는 그림 수 */
	private static final int TITLES = 50;
	private static final int WIDTH = 720;

	/** 위키의 그림 문서 */
	private record Art(String title, String name, LocalDate start) {
	}

	@Override
	public boolean isConfigured(SourceConfig config) {
		return config.get("image.banner.cn.api") != null;
	}

	@Override
	public Map<Long, String> findUrls(SourceConfig config, List<Schedule> schedules) throws IOException {
		String server = config.get("image.banner.cn.server");
		List<Schedule> targets = schedules.stream().filter(s -> Objects.equals(s.serverCode(), server)).toList();
		if (targets.isEmpty()) {
			return Map.of();
		}
		String api = config.get("image.banner.cn.api");
		LocalDate since = targets.stream().map(s -> s.startAt().toLocalDate()).min(LocalDate::compareTo).get()
				.minusDays(2);
		List<Art> arts = findArts(api, since, config.zone(server), config.get("image.banner.cn.exclude"));

		Map<Long, String> titleByBanner = new LinkedHashMap<>();
		for (Schedule s : targets) {
			Art art = match(config, s, arts);
			if (art != null) {
				titleByBanner.put(s.bannerId(), art.title());
			}
		}
		Map<String, String> urls = findThumbnails(api, titleByBanner.values().stream().distinct().toList());
		Map<Long, String> found = new LinkedHashMap<>();
		titleByBanner.forEach((id, title) -> {
			String url = urls.get(title);
			if (url != null) {
				found.put(id, url);
			}
		});
		return found;
	}

	private static Art match(SourceConfig config, Schedule schedule, List<Art> arts) {
		List<Art> named = arts.stream().filter(a -> a.name().equals(schedule.bannerName())).toList();
		if (named.size() == 1) {
			return named.get(0);
		}
		List<Art> sameDay = arts.stream().filter(a -> a.start().equals(schedule.startAt().toLocalDate())).toList();
		String rotation = config.get("image.banner.cn.rotation");
		if (sameDay.size() > 1 && rotation != null) {
			boolean standard = schedule.typeCode().equals(config.get("image.banner.cn.rotationType"));
			sameDay = sameDay.stream().filter(a -> a.name().startsWith(rotation) == standard).toList();
		}
		return sameDay.size() == 1 ? sameDay.get(0) : null;
	}

	private static List<Art> findArts(String api, LocalDate since, ZoneId zone, String exclude) throws IOException {
		String query = "[[寻访开启时间cn::≥" + since + "]]|?寻访开启时间cn|sort=寻访开启时间cn|limit=500";
		Object parsed = Json.parse(Http.get(api + "?action=ask&format=json&query=" + encode(query)));
		Map<String, Object> results = Json.obj(Json.obj(Json.obj(parsed), "query"), "results");
		if (results == null) {
			return List.of();
		}
		List<Art> arts = new ArrayList<>();
		for (Map.Entry<String, Object> e : results.entrySet()) {
			List<Object> times = Json.list(Json.obj(Json.obj(e.getValue()), "printouts"), "寻访开启时间cn");
			String title = e.getKey();
			int colon = title.indexOf(':');
			int dot = title.lastIndexOf('.');
			if (times.isEmpty() || colon < 0 || dot < colon) {
				continue; // 그림 문서가 아니다
			}
			String name = title.substring(colon + 1, dot);
			String stamp = Json.str(Json.obj(times.get(0)), "timestamp");
			if (stamp == null || !stamp.matches("\\d+") || exclude != null && name.startsWith(exclude)) {
				continue;
			}
			arts.add(new Art(title, name,
					Instant.ofEpochSecond(Long.parseLong(stamp)).atZone(zone).toLocalDate()));
		}
		return arts;
	}

	/** 문서 제목 → 폭을 줄인 그림 주소 */
	private static Map<String, String> findThumbnails(String api, List<String> titles) throws IOException {
		String host = URI.create(api).getHost();
		Map<String, String> urls = new HashMap<>();
		for (int from = 0; from < titles.size(); from += TITLES) {
			List<String> batch = titles.subList(from, Math.min(from + TITLES, titles.size()));
			Object parsed = Json.parse(Http.get(api + "?action=query&format=json&prop=imageinfo&iiprop=url&iiurlwidth="
					+ WIDTH + "&titles=" + encode(String.join("|", batch))));
			Map<String, Object> pages = Json.obj(Json.obj(Json.obj(parsed), "query"), "pages");
			if (pages == null) {
				continue;
			}
			for (Object value : pages.values()) {
				Map<String, Object> page = Json.obj(value);
				List<Object> info = Json.list(page, "imageinfo");
				if (info.isEmpty()) {
					continue;
				}
				String url = Json.str(Json.obj(info.get(0)), "thumburl");
				// 그림은 위키와 같은 도메인에서만 받는다.
				if (url != null && url.startsWith("https://") && URI.create(url).getHost().endsWith(host)) {
					urls.put(Json.str(page, "title"), url);
				}
			}
		}
		return urls;
	}

	private static String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}
}
