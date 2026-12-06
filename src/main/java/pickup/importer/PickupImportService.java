package pickup.importer;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.ServletContext;

import pickup.common.db.DBUtil;
import pickup.common.db.DataAccessException;
import pickup.common.util.Json;
import pickup.game.GameDao;
import pickup.game.GameOracleDao;
import pickup.game.GameVO;
import pickup.game.ServerVO;
import pickup.importer.source.GameDataSource;
import pickup.importer.source.ImportData;
import pickup.importer.source.SourceConfig;
import pickup.importer.source.SourceFiles;

/** {@link ImportService} 의 기본 구현 */
public class PickupImportService implements ImportService {

	private static final Logger LOG = Logger.getLogger(ImportService.class.getName());

	private static final String NEW = "NEW";
	private static final String CHANGED = "CHANGED";

	private final GameDao gameDao = new GameOracleDao();
	private final ImportDao importDao = new ImportOracleDao();

	// ------------------------------------------------------------
	// 가져오기 실행 (F-50, F-51)
	// ------------------------------------------------------------

	@Override
	public RunResult run(ServletContext context, long gameId, Long memberId, Map<String, String> uploads) {
		String source = uploads.isEmpty() ? "AUTO" : "FILE";
		GameVO game = findGame(gameId);
		if (game == null) {
			return new RunResult(false, "게임을 찾을 수 없습니다.", List.of());
		}
		SourceConfig config;
		try {
			config = SourceConfig.load(context, game.getCode());
		} catch (IOException e) {
			config = null;
		}
		GameDataSource adapter = config == null ? null : GameDataSource.of(config.getAdapter());
		if (adapter == null) {
			String message = game.getName() + "은(는) 가져오기 설정(/WEB-INF/import/" + game.getCode() + ".properties)이 없습니다.";
			importDao.insertBatch(gameId, source, memberId, "FAIL", message);
			return new RunResult(false, message, List.of());
		}

		Map<String, ImportDao.CharacterRow> characters = importDao.findCharacters(gameId);
		Set<String> unreleased = new LinkedHashSet<>();
		characters.forEach((id, row) -> {
			if (!row.released()) {
				unreleased.add(id);
			}
		});

		SourceFiles files = new SourceFiles(config);
		uploads.forEach((key, content) -> files.put(key, content, "올린 파일"));
		ImportData data;
		try {
			data = adapter.load(config, files, id -> !characters.containsKey(id), unreleased);
		} catch (IOException | IllegalArgumentException e) {
			LOG.log(Level.WARNING, "가져오기 실패", e);
			String message = "가져오지 못했습니다: " + e.getMessage()
					+ (source.equals("AUTO") ? " 파일을 직접 올려서 가져올 수 있습니다(F-50)." : "");
			importDao.insertBatch(gameId, source, memberId, "FAIL", message);
			return new RunResult(false, message, List.of());
		}

		List<ImportDao.NewItem> items = new ArrayList<>();
		List<String> warnings = new ArrayList<>(data.getWarnings());
		int[] counts = new int[6]; // 캐릭터 새/바뀜, 배너 새/바뀜, 이벤트 새/바뀜
		compareCharacters(data, characters, unreleased, items, counts);
		compareBanners(gameId, data, items, warnings, counts);
		compareEvents(gameId, data, items, counts);

		String message = String.format("캐릭터 새로 %d·바뀜 %d, 배너 새로 %d·바뀜 %d, 이벤트 새로 %d·바뀜 %d (읽은 배너 %d개, 이벤트 %d개)",
				counts[0], counts[1], counts[2], counts[3], counts[4], counts[5], data.getBanners().size(),
				data.getEvents().size());
		long batchId = importDao.insertBatch(gameId, source, memberId, "SUCCESS", message);
		if (!items.isEmpty()) {
			importDao.insertItems(gameId, batchId, items);
		}
		return new RunResult(true, items.isEmpty() ? "새로운 내용이 없습니다. " + message : message, warnings);
	}

	private void compareCharacters(ImportData data, Map<String, ImportDao.CharacterRow> existing,
			Set<String> unreleased, List<ImportDao.NewItem> items, int[] counts) {
		Set<String> ids = new LinkedHashSet<>(data.referencedCharacters());
		ids.addAll(unreleased);
		for (String id : ids) {
			ImportData.Character found = data.getCharacters().get(id);
			ImportDao.CharacterRow row = existing.get(id);
			if (found == null) {
				continue;
			}
			Map<String, Object> payload = new LinkedHashMap<>();
			payload.put("name", found.name());
			payload.put("rank", (long) found.rankNo());
			payload.put("released", found.releasedInBase());
			if (row == null) {
				items.add(new ImportDao.NewItem(ENTITY_CHARACTER, null, id, NEW, Json.write(payload)));
				counts[0]++;
			} else if (!row.released() && found.releasedInBase()) {
				payload.put("prevName", row.name());
				items.add(new ImportDao.NewItem(ENTITY_CHARACTER, null, id, CHANGED, Json.write(payload)));
				counts[1]++;
			}
		}
	}

	private void compareBanners(long gameId, ImportData data, List<ImportDao.NewItem> items, List<String> warnings,
			int[] counts) {
		Map<String, Long> serverIds = new HashMap<>();
		List<ServerVO> servers = gameDao.findServers(gameId);
		for (ServerVO s : servers) {
			serverIds.put(s.getCode(), s.getId());
		}
		Long baseId = servers.isEmpty() ? null : servers.get(0).getId();
		Map<String, ImportDao.TypeInfo> types = importDao.findTypes(gameId);
		Map<String, ImportDao.ScheduleRow> schedules = importDao.findSchedules(gameId);
		Set<String> warnedTypes = new HashSet<>();

		for (ImportData.Banner b : data.getBanners()) {
			Long serverId = serverIds.get(b.serverCode);
			if (serverId == null) {
				continue;
			}
			if (!types.containsKey(b.typeCode)) {
				if (warnedTypes.add(b.typeCode)) {
					warnings.add("배너 종류 " + b.typeCode + " 가 등록되지 않아 그 종류의 배너는 가져오지 않았습니다.");
				}
				continue;
			}
			ImportDao.ScheduleRow row = schedules.get(serverId + ":" + b.externalId);
			boolean base = serverId.equals(baseId);
			Map<String, Object> payload = bannerPayload(b);
			if (row == null) {
				items.add(new ImportDao.NewItem(ENTITY_BANNER, serverId, b.externalId, NEW, Json.write(payload)));
				counts[2]++;
				continue;
			}
			boolean changed = !row.start().equals(b.start) || !row.end().equals(b.end)
					|| (base && !Objects.equals(row.bannerName(), b.name))
					|| (row.pickupCount() == 0 && !b.pickups.isEmpty())
					|| (row.availCount() == 0 && !b.avail.isEmpty());
			if (changed) {
				Map<String, Object> prev = new LinkedHashMap<>();
				prev.put("name", row.bannerName());
				prev.put("start", row.start().toString());
				prev.put("end", row.end().toString());
				payload.put("prev", prev);
				items.add(new ImportDao.NewItem(ENTITY_BANNER, serverId, b.externalId, CHANGED, Json.write(payload)));
				counts[3]++;
			}
		}
	}

	/**
	 * 앞으로의 계획에 필요한 것만 새 항목으로 둔다. 기준 서버는 아직 끝나지 않았거나 예상 일정을 넣어 둔 이벤트,
	 * 다른 서버는 기준 서버 예상 일정이 아직 지나지 않은 이벤트
	 */
	private void compareEvents(long gameId, ImportData data, List<ImportDao.NewItem> items, int[] counts) {
		List<ServerVO> servers = gameDao.findServers(gameId);
		Map<String, Long> serverIds = new HashMap<>();
		for (ServerVO s : servers) {
			serverIds.put(s.getCode(), s.getId());
		}
		Long baseId = servers.isEmpty() ? null : servers.get(0).getId();
		Map<String, ImportDao.EventScheduleRow> schedules = importDao.findEventSchedules(gameId);
		Set<String> known = new HashSet<>();
		schedules.keySet().forEach(key -> known.add(key.substring(key.indexOf(':') + 1)));
		LocalDateTime now = LocalDateTime.now();

		for (ImportData.Event e : data.getEvents()) {
			Long serverId = serverIds.get(e.serverCode());
			if (serverId == null) {
				continue;
			}
			ImportDao.EventScheduleRow row = schedules.get(serverId + ":" + e.externalId());
			boolean base = serverId.equals(baseId);
			Map<String, Object> payload = new LinkedHashMap<>();
			payload.put("name", e.name());
			payload.put("server", e.serverCode());
			payload.put("start", e.start().toString());
			payload.put("end", e.end().toString());
			if (e.expectedStart() != null) {
				payload.put("expectedStart", e.expectedStart().toString());
				payload.put("expectedEnd", e.expectedEnd().toString());
			}
			if (row == null) {
				boolean needed = base ? !e.end().isBefore(now) || known.contains(e.externalId())
						: e.expectedEnd() != null && !e.expectedEnd().isBefore(now);
				if (needed) {
					items.add(new ImportDao.NewItem(ENTITY_EVENT, serverId, e.externalId(), NEW, Json.write(payload)));
					counts[4]++;
				}
				continue;
			}
			// 관리자 화면은 분 단위로 저장하므로 분까지만 비교한다.
			boolean changed = !sameMinute(row.start(), e.start()) || !sameMinute(row.end(), e.end())
					|| !row.confirmed() || (base && !Objects.equals(row.name(), e.name()));
			if (changed) {
				Map<String, Object> prev = new LinkedHashMap<>();
				prev.put("name", row.name());
				prev.put("start", row.start().toString());
				prev.put("end", row.end().toString());
				payload.put("prev", prev);
				items.add(new ImportDao.NewItem(ENTITY_EVENT, serverId, e.externalId(), CHANGED, Json.write(payload)));
				counts[5]++;
			}
		}
	}

	private static boolean sameMinute(LocalDateTime a, LocalDateTime b) {
		return a.truncatedTo(ChronoUnit.MINUTES).equals(b.truncatedTo(ChronoUnit.MINUTES));
	}

	private static Map<String, Object> bannerPayload(ImportData.Banner b) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("name", b.name);
		payload.put("typeCode", b.typeCode);
		payload.put("sourceType", b.sourceType);
		payload.put("server", b.serverCode);
		payload.put("start", b.start.toString());
		payload.put("end", b.end.toString());
		List<Object> pickups = new ArrayList<>();
		for (ImportData.Pick p : b.pickups) {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("id", p.characterId());
			m.put("rank", (long) p.rankNo());
			m.put("weight", p.weight());
			pickups.add(m);
		}
		payload.put("pickups", pickups);
		payload.put("avail", new ArrayList<>(b.avail));
		payload.put("availWeights", new LinkedHashMap<String, Object>(b.availWeights));
		payload.put("pairServer", b.pairServerCode);
		payload.put("pairExternalId", b.pairExternalId);
		payload.put("detailSource", b.detailSource);
		return payload;
	}

	// ------------------------------------------------------------
	// 목록 (F-52)
	// ------------------------------------------------------------

	@Override
	public List<ImportDao.ItemRow> getWaitingItems(long gameId) {
		return importDao.findWaitingItems(gameId);
	}

	@Override
	public List<ImportDao.BatchRow> getRecentBatches(long gameId) {
		return importDao.findRecentBatches(gameId, 5);
	}

	// ------------------------------------------------------------
	// 반영·제외 (F-53)
	// ------------------------------------------------------------

	@Override
	public List<String> apply(long gameId, List<Long> itemIds, Long memberId) {
		Map<Long, ImportDao.ItemRow> waiting = waitingById(gameId);
		List<ImportDao.ItemRow> items = new ArrayList<>();
		for (long id : itemIds) {
			ImportDao.ItemRow item = waiting.get(id);
			if (item != null) {
				items.add(item);
			}
		}
		// 배너가 캐릭터를 찾을 수 있도록 캐릭터를 먼저 반영한다.
		items.sort((a, b) -> Boolean.compare(!ENTITY_CHARACTER.equals(a.entityType()),
				!ENTITY_CHARACTER.equals(b.entityType())));

		Context ctx = new Context(gameId);
		List<String> messages = new ArrayList<>();
		int applied = 0;
		for (ImportDao.ItemRow item : items) {
			try (Connection conn = DBUtil.getConnection()) {
				conn.setAutoCommit(false);
				try {
					String note = switch (item.entityType()) {
						case ENTITY_CHARACTER -> applyCharacter(conn, ctx, item);
						case ENTITY_EVENT -> applyEvent(conn, ctx, item);
						default -> applyBanner(conn, ctx, item);
					};
					importDao.markItem(conn, item.id(), "APPLIED", memberId);
					conn.commit();
					applied++;
					if (note != null) {
						messages.add(item.externalId() + ": " + note);
					}
				} catch (ApplyException e) {
					conn.rollback();
					messages.add(item.externalId() + ": 반영하지 못했습니다. " + e.getMessage());
				} catch (SQLException | RuntimeException e) {
					conn.rollback();
					LOG.log(Level.WARNING, "반영 실패: " + item.externalId(), e);
					messages.add(item.externalId() + ": 반영 중 오류가 났습니다. " + e.getMessage());
				}
			} catch (SQLException e) {
				throw new DataAccessException("반영 실패", e);
			}
		}
		messages.add(0, applied + "건을 반영했습니다.");
		return messages;
	}

	@Override
	public int exclude(long gameId, List<Long> itemIds, Long memberId) {
		Map<Long, ImportDao.ItemRow> waiting = waitingById(gameId);
		int count = 0;
		try (Connection conn = DBUtil.getConnection()) {
			for (long id : itemIds) {
				if (waiting.containsKey(id)) {
					importDao.markItem(conn, id, "EXCLUDED", memberId);
					count++;
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("제외 실패", e);
		}
		return count;
	}

	/** 이 게임의 확인 대기 항목만 반영·제외할 수 있다. */
	private Map<Long, ImportDao.ItemRow> waitingById(long gameId) {
		Map<Long, ImportDao.ItemRow> map = new HashMap<>();
		for (ImportDao.ItemRow row : importDao.findWaitingItems(gameId)) {
			map.put(row.id(), row);
		}
		return map;
	}

	/** 반영 중 쓰는 게임 기준 데이터 */
	private final class Context {
		final long gameId;
		final Map<String, Long> serverIds = new HashMap<>();
		final Map<Long, String> serverCodes = new HashMap<>();
		final Long baseServerId;
		final Map<String, ImportDao.TypeInfo> types;
		final Map<Integer, Long> rarities;

		Context(long gameId) {
			this.gameId = gameId;
			List<ServerVO> servers = gameDao.findServers(gameId);
			for (ServerVO s : servers) {
				serverIds.put(s.getCode(), s.getId());
				serverCodes.put(s.getId(), s.getCode());
			}
			baseServerId = servers.isEmpty() ? null : servers.get(0).getId();
			types = importDao.findTypes(gameId);
			rarities = importDao.findRarities(gameId);
		}
	}

	private static final class ApplyException extends Exception {
		private static final long serialVersionUID = 1L;

		ApplyException(String message) {
			super(message);
		}
	}

	private String applyCharacter(Connection conn, Context ctx, ImportDao.ItemRow item)
			throws SQLException, ApplyException {
		Map<String, Object> p = Json.obj(Json.parse(item.payload()));
		String name = Json.str(p, "name");
		boolean released = Boolean.TRUE.equals(p.get("released"));
		Long rank = Json.num(p, "rank");
		if (importDao.findCharacterId(conn, ctx.gameId, item.externalId()) != null) {
			importDao.updateCharacter(conn, ctx.gameId, item.externalId(), name, released);
			return null;
		}
		Long rarityId = rank == null ? null : ctx.rarities.get(rank.intValue());
		if (rarityId == null) {
			throw new ApplyException("등급(" + rank + ")이 이 게임에 없습니다.");
		}
		importDao.insertCharacter(conn, ctx.gameId, item.externalId(), name, rarityId, released);
		return null;
	}

	private String applyBanner(Connection conn, Context ctx, ImportDao.ItemRow item)
			throws SQLException, ApplyException {
		Map<String, Object> p = Json.obj(Json.parse(item.payload()));
		long serverId = item.serverId();
		boolean base = Objects.equals(ctx.baseServerId, serverId);
		ImportDao.TypeInfo type = ctx.types.get(Json.str(p, "typeCode"));
		if (type == null) {
			throw new ApplyException("배너 종류 " + Json.str(p, "typeCode") + " 가 없습니다.");
		}
		String name = Json.str(p, "name");
		LocalDateTime start = LocalDateTime.parse(Json.str(p, "start"));
		LocalDateTime end = LocalDateTime.parse(Json.str(p, "end"));

		// 1. 이미 있는 일정이면 고친다.
		Long bannerId = importDao.findBannerBySchedule(conn, serverId, item.externalId());
		if (bannerId != null) {
			importDao.upsertSchedule(conn, bannerId, serverId, item.externalId(), start, end, true);
			if (base) {
				importDao.updateBannerName(conn, bannerId, name);
			} else {
				updateExpected(conn, ctx, type, bannerId, start, end);
			}
			return fillDetail(conn, ctx, bannerId, p);
		}

		// 2. 짝지은 다른 서버 배너가 있으면 그 배너에 일정을 더한다.
		Long pairServer = ctx.serverIds.get(Json.str(p, "pairServer"));
		String pairExternal = Json.str(p, "pairExternalId");
		if (pairServer != null && pairExternal != null) {
			Long pairBanner = importDao.findBannerBySchedule(conn, pairServer, pairExternal);
			if (pairBanner != null) {
				String[] mine = importDao.findSchedule(conn, pairBanner, serverId);
				if (mine == null || mine[0] == null || mine[0].equals(item.externalId())) {
					importDao.upsertSchedule(conn, pairBanner, serverId, item.externalId(), start, end, true);
					if (base) {
						importDao.updateBannerName(conn, pairBanner, name);
					}
					String detail = fillDetail(conn, ctx, pairBanner, p);
					String note = mine != null && "N".equals(mine[1]) ? "예상 일정을 확정 일정으로 바꿨습니다." : "짝 배너에 일정을 넣었습니다.";
					return detail == null ? note : note + " " + detail;
				}
			}
		}

		// 3. 새 배너
		if (type.defaultRuleId() == null) {
			throw new ApplyException("배너 종류 " + type.code() + " 에 기본 규칙이 없어 새 배너를 만들 수 없습니다. 배너 종류에 규칙을 먼저 연결해 주세요.");
		}
		int resolvablePickups = 0;
		for (Object o : Json.list(p, "pickups")) {
			String id = Json.str(Json.obj(o), "id");
			if (id != null && importDao.findCharacterId(conn, ctx.gameId, id) != null) {
				resolvablePickups++;
			}
		}
		// 픽업까지 들어 있으면 바로 공개하고, 없으면 관리자가 픽업을 넣은 뒤 공개하도록 확인 대기로 둔다.
		String status = resolvablePickups > 0 ? "ACTIVE" : "PENDING";
		long newId = importDao.insertBanner(conn, ctx.gameId, type.id(), type.defaultRuleId(), name, status);
		importDao.upsertSchedule(conn, newId, serverId, item.externalId(), start, end, true);
		String note = "PENDING".equals(status) ? "픽업이 없어 확인 대기(PENDING)로 만들었습니다." : null;
		if (!base && ctx.baseServerId != null && type.leadDays() != null) {
			importDao.upsertSchedule(conn, newId, ctx.baseServerId, null,
					start.plusDays(type.leadDays()), end.plusDays(type.leadDays()), false);
		}
		String detail = fillDetail(conn, ctx, newId, p);
		return join(note, detail);
	}

	/** 이벤트 일정을 넣는다. 보상과 상태는 관리자가 정한 것을 바꾸지 않는다. */
	private String applyEvent(Connection conn, Context ctx, ImportDao.ItemRow item) throws SQLException {
		Map<String, Object> p = Json.obj(Json.parse(item.payload()));
		long serverId = item.serverId();
		boolean base = Objects.equals(ctx.baseServerId, serverId);
		String name = Json.str(p, "name");
		Long eventId = importDao.findEventId(conn, ctx.gameId, item.externalId());
		boolean created = eventId == null;
		if (created) {
			eventId = importDao.insertEvent(conn, ctx.gameId, item.externalId(), name);
		} else if (base) {
			importDao.updateEventName(conn, eventId, name);
		}
		importDao.upsertEventSchedule(conn, eventId, serverId, LocalDateTime.parse(Json.str(p, "start")),
				LocalDateTime.parse(Json.str(p, "end")), true);
		String expected = Json.str(p, "expectedStart");
		if (!base && ctx.baseServerId != null && expected != null
				&& !Boolean.TRUE.equals(importDao.findEventConfirmed(conn, eventId, ctx.baseServerId))) {
			importDao.upsertEventSchedule(conn, eventId, ctx.baseServerId, LocalDateTime.parse(expected),
					LocalDateTime.parse(Json.str(p, "expectedEnd")), false);
		}
		return created ? "확인 대기(PENDING) 이벤트로 만들었습니다. 이벤트 관리에서 보상을 넣고 사용으로 바꿔 주세요." : null;
	}

	/** 기준 서버 일정이 예상(N)이면 다른 서버 일정에 맞춰 다시 계산한다. */
	private void updateExpected(Connection conn, Context ctx, ImportDao.TypeInfo type, long bannerId,
			LocalDateTime start, LocalDateTime end) throws SQLException {
		if (ctx.baseServerId == null || type.leadDays() == null) {
			return;
		}
		String[] baseSchedule = importDao.findSchedule(conn, bannerId, ctx.baseServerId);
		if (baseSchedule != null && "N".equals(baseSchedule[1])) {
			importDao.upsertSchedule(conn, bannerId, ctx.baseServerId, baseSchedule[0],
					start.plusDays(type.leadDays()), end.plusDays(type.leadDays()), false);
		}
	}

	/** 배너에 픽업이나 출현 목록이 없으면 가져온 것으로 채운다. 없는 캐릭터는 건너뛰고 알린다. */
	private String fillDetail(Connection conn, Context ctx, long bannerId, Map<String, Object> p) throws SQLException {
		int missing = 0;
		List<Long> pickupIds = new ArrayList<>();
		if (importDao.countPickups(conn, bannerId) == 0) {
			List<long[]> rows = new ArrayList<>();
			List<BigDecimal> weights = new ArrayList<>();
			int order = 1;
			for (Object o : Json.list(p, "pickups")) {
				Map<String, Object> m = Json.obj(o);
				Long id = importDao.findCharacterId(conn, ctx.gameId, Json.str(m, "id"));
				if (id == null) {
					missing++;
					continue;
				}
				BigDecimal weight = Json.dec(m, "weight");
				rows.add(new long[] { id, order++ });
				weights.add(weight == null || weight.signum() <= 0 ? BigDecimal.ONE : weight);
				pickupIds.add(id);
			}
			importDao.insertPickups(conn, bannerId, rows, weights);
		}
		if (importDao.countAvail(conn, bannerId) == 0 && !Json.list(p, "avail").isEmpty()) {
			Set<Long> ids = new LinkedHashSet<>(pickupIds);
			for (Object o : Json.list(p, "avail")) {
				Long id = o instanceof String s ? importDao.findCharacterId(conn, ctx.gameId, s) : null;
				if (id == null) {
					missing++;
				} else {
					ids.add(id);
				}
			}
			importDao.insertAvail(conn, bannerId, new ArrayList<>(ids));
			Map<String, Object> weights = Json.obj(p, "availWeights");
			if (weights != null) {
				for (String externalId : weights.keySet()) {
					Long id = importDao.findCharacterId(conn, ctx.gameId, externalId);
					BigDecimal weight = Json.dec(weights, externalId);
					if (id != null && weight != null && weight.signum() > 0) {
						importDao.updateAvailWeight(conn, bannerId, id, weight);
					}
				}
			}
		}
		return missing > 0 ? "DB에 없는 캐릭터 " + missing + "명은 넣지 못했습니다(캐릭터 항목을 먼저 반영하세요)." : null;
	}

	private static String join(String a, String b) {
		if (a == null) {
			return b;
		}
		return b == null ? a : a + " " + b;
	}

	private GameVO findGame(long gameId) {
		for (GameVO g : gameDao.findActiveGames()) {
			if (g.getId() == gameId) {
				return g;
			}
		}
		return null;
	}
}
