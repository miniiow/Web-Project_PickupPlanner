package pickup.importer.source;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 공개 데이터에서 읽은 배너·캐릭터·이벤트 일정. 게임에 상관없는 형식이다. */
public class ImportData {

	/** 픽업 한 명. weight 는 픽업 몫을 나누는 비율 */
	public record Pick(String characterId, int rankNo, BigDecimal weight) {
	}

	/** 배너 하나(서버 하나의 일정) */
	public static class Banner {
		public String serverCode;
		public String externalId;
		public String name;
		public String sourceType;
		/** banner_type.code */
		public String typeCode;
		/** 그 서버의 현지 시각 */
		public LocalDateTime start;
		public LocalDateTime end;
		public final List<Pick> pickups = new ArrayList<>();
		/** 출현 목록 캐릭터 ID (등급 높은 순). 비어 있으면 모른다 */
		public final List<String> avail = new ArrayList<>();
		/** 출현 목록 중 더 잘 나오는 캐릭터 ID → 가중치(보통 캐릭터 1 에 대한 비율) */
		public final Map<String, BigDecimal> availWeights = new LinkedHashMap<>();
		/** 짝지은 다른 서버의 배너 ID */
		public String pairServerCode;
		public String pairExternalId;
		/** 픽업·출현 목록을 가져온 곳 (예: PRTS) */
		public String detailSource;
	}

	/**
	 * 이벤트 하나(서버 하나의 일정). 같은 이벤트는 서버가 달라도 externalId 가 같다.
	 * expectedStart·expectedEnd 는 기준 서버에 아직 없는 다른 서버 이벤트의 기준 서버 예상 일정이고, 아니면 null
	 */
	public record Event(String serverCode, String externalId, String name, LocalDateTime start, LocalDateTime end,
			LocalDateTime expectedStart, LocalDateTime expectedEnd) {
	}

	/** 캐릭터 이름과 등급 */
	public record Character(String externalId, String name, int rankNo, boolean releasedInBase) {
	}

	private final List<Banner> banners = new ArrayList<>();
	private final Map<String, Character> characters = new LinkedHashMap<>();
	private final List<String> warnings = new ArrayList<>();
	private final List<Event> events = new ArrayList<>();

	public List<Banner> getBanners() {
		return banners;
	}

	/** 배너에 나오는 캐릭터 중 이름을 찾은 것 */
	public Map<String, Character> getCharacters() {
		return characters;
	}

	public List<Event> getEvents() {
		return events;
	}

	public List<String> getWarnings() {
		return warnings;
	}

	/** 배너에 나오는 모든 캐릭터 ID */
	public Set<String> referencedCharacters() {
		Set<String> ids = new LinkedHashSet<>();
		for (Banner b : banners) {
			for (Pick p : b.pickups) {
				ids.add(p.characterId());
			}
			ids.addAll(b.avail);
		}
		return ids;
	}
}
