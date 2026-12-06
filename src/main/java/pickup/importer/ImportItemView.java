package pickup.importer;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.TreeMap;

import pickup.common.util.Json;

/** 확인 대기 항목을 화면에 보일 모양 (F-52) */
public class ImportItemView {

	private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

	private final long id;
	private final String entityType;
	private final String serverCode;
	private final String externalId;
	private final String changeType;
	private final String name;
	private final String period;
	private final String previous;
	private final String pickupSummary;
	private final int availCount;
	private final String pair;
	private final String detailSource;
	private final String typeCode;
	private final Long rank;
	private final boolean released;
	private final String expected;

	public ImportItemView(ImportDao.ItemRow row, Map<Long, String> serverCodes) {
		Map<String, Object> p = Json.obj(Json.parse(row.payload()));
		this.id = row.id();
		this.entityType = row.entityType();
		this.serverCode = row.serverId() == null ? "" : serverCodes.getOrDefault(row.serverId(), "");
		this.externalId = row.externalId();
		this.changeType = row.changeType();
		this.name = Json.str(p, "name");
		this.typeCode = Json.str(p, "typeCode");
		this.rank = Json.num(p, "rank");
		this.released = Boolean.TRUE.equals(p == null ? null : p.get("released"));
		this.period = range(Json.str(p, "start"), Json.str(p, "end"));
		this.expected = range(Json.str(p, "expectedStart"), Json.str(p, "expectedEnd"));

		Map<String, Object> prev = Json.obj(p, "prev");
		if (prev != null) {
			this.previous = Json.str(prev, "name") + " / " + range(Json.str(prev, "start"), Json.str(prev, "end"));
		} else {
			this.previous = Json.str(p, "prevName");
		}

		Map<Long, Integer> byRank = new TreeMap<>((a, b) -> Long.compare(b, a));
		for (Object o : Json.list(p, "pickups")) {
			Long r = Json.num(Json.obj(o), "rank");
			byRank.merge(r == null ? 0L : r, 1, Integer::sum);
		}
		StringBuilder sb = new StringBuilder();
		byRank.forEach((r, n) -> sb.append(sb.length() == 0 ? "" : " · ").append(r).append("성 ").append(n));
		this.pickupSummary = sb.toString();
		this.availCount = Json.list(p, "avail").size();
		String pairServer = Json.str(p, "pairServer");
		String pairId = Json.str(p, "pairExternalId");
		this.pair = pairId == null ? "" : pairServer + " " + pairId;
		this.detailSource = Json.str(p, "detailSource");
	}

	private static String range(String start, String end) {
		if (start == null || end == null) {
			return "";
		}
		return LocalDateTime.parse(start).format(FORMAT) + " ~ " + LocalDateTime.parse(end).format(FORMAT);
	}

	public long getId() {
		return id;
	}

	public String getEntityType() {
		return entityType;
	}

	public boolean isBanner() {
		return "BANNER".equals(entityType);
	}

	public boolean isEvent() {
		return "EVENT".equals(entityType);
	}

	/** 이벤트: 함께 만들 기준 서버 예상 일정. 없으면 빈 문자열 */
	public String getExpected() {
		return expected;
	}

	public String getServerCode() {
		return serverCode;
	}

	public String getExternalId() {
		return externalId;
	}

	public String getChangeType() {
		return changeType;
	}

	public boolean isNewItem() {
		return "NEW".equals(changeType);
	}

	public String getName() {
		return name;
	}

	public String getPeriod() {
		return period;
	}

	/** 바뀐 항목의 이전 값 */
	public String getPrevious() {
		return previous;
	}

	public String getPickupSummary() {
		return pickupSummary;
	}

	public int getAvailCount() {
		return availCount;
	}

	public String getPair() {
		return pair;
	}

	public String getDetailSource() {
		return detailSource;
	}

	public String getTypeCode() {
		return typeCode;
	}

	public Long getRank() {
		return rank;
	}

	public boolean isReleased() {
		return released;
	}
}
