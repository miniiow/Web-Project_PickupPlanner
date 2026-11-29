package pickup.importer.source;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import pickup.common.util.Json;

/**
 * 명일방주 공개 데이터 읽기.
 * <ul>
 * <li>krGacha, cnGacha 의 gachaPoolClient: 서버별 배너 이름·종류·일정</li>
 * <li>poolDetail(PRTS) 의 gachaPoolDetail.detailInfo: 중국 서버 배너의 픽업(upCharInfo)과 출현 목록(availCharInfo).
 * rarityRank 는 0 부터라서 1 을 더해 등급(rank_no)으로 쓴다(5 → 6성).</li>
 * <li>한국·중국 짝짓기: 한정은 limitParam.limitedCharId, 콜라보는 linkageParam.guaranteeTarget6Char 가 같은 배너끼리
 * 시작일 순서대로 짝짓는다. 표준은 한국이 중국 순서를 따르지 않아 짝짓지 않는다.</li>
 * </ul>
 */
public class ArknightsDataSource implements GameDataSource {

	static final String KR = "KR";
	static final String CN = "CN";
	private static final String DETAIL_SOURCE = "PRTS";
	private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

	@Override
	public ImportData load(SourceConfig config, SourceFiles files, Predicate<String> needInfo,
			Set<String> knownUnreleased) throws IOException {
		ImportData data = new ImportData();
		Map<String, String> typeMap = config.typeMap();
		long cutoff = Instant.now().minus(Duration.ofDays(config.sinceDays())).getEpochSecond();

		Map<String, Map<String, Object>> details = poolDetails(files.get("poolDetail"));
		Map<ImportData.Banner, String> keys = new IdentityHashMap<>();
		List<ImportData.Banner> kr = banners(KR, files.get("krGacha"), typeMap, cutoff, config.zone(KR), keys);
		// 중국 배너는 한국보다 앞서므로 짝을 찾을 때는 기간 제한 없이 모두 본다.
		List<ImportData.Banner> cn = banners(CN, files.get("cnGacha"), typeMap, Long.MIN_VALUE, config.zone(CN), keys);

		for (ImportData.Banner b : cn) {
			fillDetail(b, details.get(b.externalId));
		}
		pair(kr, cn, keys);
		data.getBanners().addAll(kr);
		ZoneId cnZone = config.zone(CN);
		for (ImportData.Banner b : cn) {
			// 기간 안의 중국 배너와, 기간 밖이라도 가져오는 한국 배너의 짝은 넣는다.
			if (b.pairExternalId != null || b.end.atZone(cnZone).toEpochSecond() >= cutoff) {
				data.getBanners().add(b);
			}
		}

		loadCharacters(data, files, needInfo, knownUnreleased);
		return data;
	}

	private static List<ImportData.Banner> banners(String server, String json, Map<String, String> typeMap,
			long cutoff, ZoneId zone, Map<ImportData.Banner, String> keys) {
		List<ImportData.Banner> list = new ArrayList<>();
		Map<String, Object> root = Json.obj(Json.parse(json));
		for (Object item : Json.list(root, "gachaPoolClient")) {
			Map<String, Object> pool = Json.obj(item);
			String sourceType = pool == null ? null : String.valueOf(pool.get("gachaRuleType"));
			String typeCode = typeMap.get(sourceType);
			Long open = Json.num(pool, "openTime");
			Long end = Json.num(pool, "endTime");
			String id = Json.str(pool, "gachaPoolId");
			if (typeCode == null || open == null || end == null || id == null || end < cutoff) {
				continue;
			}
			ImportData.Banner b = new ImportData.Banner();
			b.serverCode = server;
			b.externalId = id;
			b.name = Json.str(pool, "gachaPoolName");
			b.sourceType = sourceType;
			b.typeCode = typeCode;
			b.start = LocalDateTime.ofInstant(Instant.ofEpochSecond(open), zone);
			b.end = LocalDateTime.ofInstant(Instant.ofEpochSecond(end), zone);
			String target = Json.str(Json.obj(pool, "limitParam"), "limitedCharId");
			if (target == null) {
				target = Json.str(Json.obj(pool, "linkageParam"), "guaranteeTarget6Char");
			}
			if (target != null) {
				keys.put(b, typeCode + ":" + target);
			}
			list.add(b);
		}
		list.sort(Comparator.comparing((ImportData.Banner x) -> x.start));
		return list;
	}

	private static Map<String, Map<String, Object>> poolDetails(String json) {
		Map<String, Map<String, Object>> map = new HashMap<>();
		for (Object item : Json.list(Json.obj(Json.parse(json)), "gachaPoolClient")) {
			Map<String, Object> pool = Json.obj(item);
			Map<String, Object> info = Json.obj(Json.obj(pool, "gachaPoolDetail"), "detailInfo");
			String id = Json.str(pool, "gachaPoolId");
			if (id != null && info != null) {
				map.put(id, info);
			}
		}
		return map;
	}

	/** PRTS 의 픽업과 출현 목록 */
	private static void fillDetail(ImportData.Banner b, Map<String, Object> info) {
		if (info == null) {
			return;
		}
		b.detailSource = DETAIL_SOURCE;
		List<Map<String, Object>> avail = new ArrayList<>();
		for (Object o : Json.list(Json.obj(info, "availCharInfo"), "perAvailList")) {
			Map<String, Object> m = Json.obj(o);
			if (m != null) {
				avail.add(m);
			}
		}
		avail.sort(Comparator.comparing((Map<String, Object> m) -> rank(m)).reversed());
		Set<String> seen = new LinkedHashSet<>();
		for (Map<String, Object> m : avail) {
			for (Object id : Json.list(m, "charIdList")) {
				if (id instanceof String s) {
					seen.add(s);
				}
			}
		}
		b.avail.addAll(seen);

		for (Object o : Json.list(Json.obj(info, "upCharInfo"), "perCharList")) {
			Map<String, Object> m = Json.obj(o);
			if (m == null) {
				continue;
			}
			BigDecimal percent = Json.dec(m, "percent");
			BigDecimal weight = percent == null || percent.signum() <= 0
					? BigDecimal.ONE
					: percent.multiply(HUNDRED).setScale(2, RoundingMode.HALF_UP);
			if (weight.signum() <= 0) {
				weight = BigDecimal.ONE;
			}
			for (Object id : Json.list(m, "charIdList")) {
				if (id instanceof String s) {
					b.pickups.add(new ImportData.Pick(s, rank(m), weight));
				}
			}
		}
	}

	/** rarityRank(0~5) → 등급(1~6) */
	private static int rank(Map<String, Object> m) {
		Long r = Json.num(m, "rarityRank");
		return r == null ? 0 : r.intValue() + 1;
	}

	/** 같은 열쇠(한정·콜라보 대상 캐릭터)의 배너를 시작일 순서대로 짝짓는다. 한국 배너는 짝의 픽업·출현 목록을 쓴다. */
	private static void pair(List<ImportData.Banner> kr, List<ImportData.Banner> cn, Map<ImportData.Banner, String> keys) {
		Map<String, List<ImportData.Banner>> cnByKey = new LinkedHashMap<>();
		for (ImportData.Banner b : cn) {
			String key = keys.get(b);
			if (key != null) {
				cnByKey.computeIfAbsent(key, k -> new ArrayList<>()).add(b);
			}
		}
		Map<String, Integer> used = new HashMap<>();
		for (ImportData.Banner k : kr) {
			String key = keys.get(k);
			List<ImportData.Banner> candidates = key == null ? null : cnByKey.get(key);
			if (candidates == null) {
				continue;
			}
			int index = used.getOrDefault(key, 0);
			if (index >= candidates.size()) {
				continue;
			}
			used.put(key, index + 1);
			ImportData.Banner c = candidates.get(index);
			k.pairServerCode = CN;
			k.pairExternalId = c.externalId;
			c.pairServerCode = KR;
			c.pairExternalId = k.externalId;
			k.pickups.addAll(c.pickups);
			k.avail.addAll(c.avail);
			k.detailSource = c.detailSource;
		}
	}

	/** 이름을 모르는 캐릭터만 캐릭터 표를 받아 찾는다. 한국 표에 있으면 기준 서버 출시, 중국 표에만 있으면 미출시 */
	private static void loadCharacters(ImportData data, SourceFiles files, Predicate<String> needInfo,
			Set<String> knownUnreleased) throws IOException {
		Map<String, Integer> usedRank = new HashMap<>();
		for (ImportData.Banner b : data.getBanners()) {
			for (ImportData.Pick p : b.pickups) {
				usedRank.putIfAbsent(p.characterId(), p.rankNo());
			}
		}
		Set<String> need = new LinkedHashSet<>();
		for (String id : data.referencedCharacters()) {
			if (needInfo.test(id)) {
				need.add(id);
			}
		}
		Set<String> check = new LinkedHashSet<>(need);
		check.addAll(knownUnreleased);
		if (check.isEmpty()) {
			return;
		}

		Map<String, ImportData.Character> found = data.getCharacters();
		Map<String, Map<String, Object>> krTable = characterTable(files.get("krCharacter"));
		for (String id : check) {
			Map<String, Object> c = krTable.get(id);
			if (c != null && Json.str(c, "name") != null) {
				found.put(id, new ImportData.Character(id, Json.str(c, "name"), rarity(c), true));
			}
		}
		Set<String> missing = new LinkedHashSet<>(need);
		missing.removeAll(found.keySet());
		if (missing.isEmpty()) {
			return;
		}
		Map<String, Map<String, Object>> cnTable = characterTable(files.get("cnCharacter"));
		for (String id : missing) {
			Map<String, Object> c = cnTable.get(id);
			if (c != null && Json.str(c, "name") != null) {
				found.put(id, new ImportData.Character(id, Json.str(c, "name"), rarity(c), false));
			} else {
				data.getWarnings().add("캐릭터 " + id + " 의 이름을 찾지 못해 ID 를 이름으로 씁니다.");
				found.put(id, new ImportData.Character(id, id, usedRank.getOrDefault(id, 0), false));
			}
		}
	}

	private static Map<String, Map<String, Object>> characterTable(String json) {
		Map<String, Map<String, Object>> map = new HashMap<>();
		Map<String, Object> root = Json.obj(Json.parse(json));
		if (root != null) {
			for (Map.Entry<String, Object> e : root.entrySet()) {
				if (e.getKey().startsWith("char_") && e.getValue() instanceof Map) {
					map.put(e.getKey(), Json.obj(e.getValue()));
				}
			}
		}
		return map;
	}

	/** "TIER_6" 이거나 0 부터 센 숫자(5) */
	private static int rarity(Map<String, Object> c) {
		Object r = c.get("rarity");
		if (r instanceof String s && s.startsWith("TIER_")) {
			try {
				return Integer.parseInt(s.substring(5));
			} catch (NumberFormatException e) {
				return 0;
			}
		}
		if (r instanceof Long n) {
			return n.intValue() + 1;
		}
		return 0;
	}
}
