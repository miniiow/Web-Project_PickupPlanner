package pickup.importer;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** 가져오기(F-50~F-53): 실행 기록, 확인 대기 항목, 반영에 쓰는 조회·저장 */
public interface ImportDao {

	public record TypeInfo(long id, String code, Long defaultRuleId, Integer leadDays) {
	}

	public record CharacterRow(long id, String name, boolean released) {
	}

	/** 서버 일정으로 찾은 배너 */
	public record ScheduleRow(long bannerId, String bannerName, LocalDateTime start, LocalDateTime end,
			boolean confirmed, int pickupCount, int availCount) {
	}

	Map<String, TypeInfo> findTypes(long gameId);

	/** 등급(rank_no) → rarity_id */
	Map<Integer, Long> findRarities(long gameId);

	/** external_id → 캐릭터 */
	Map<String, CharacterRow> findCharacters(long gameId);

	/** "서버ID:배너ID" → 이미 있는 배너 일정 */
	Map<String, ScheduleRow> findSchedules(long gameId);

	/** 서버 일정으로 찾은 이벤트 */
	public record EventScheduleRow(String name, LocalDateTime start, LocalDateTime end, boolean confirmed) {
	}

	/** "서버ID:이벤트ID" → 이미 있는 이벤트 일정 */
	Map<String, EventScheduleRow> findEventSchedules(long gameId);

	public record ItemRow(long id, long batchId, String entityType, Long serverId, String externalId,
			String changeType, String payload, String status, LocalDateTime executedAt) {
	}

	public record BatchRow(long id, String source, LocalDateTime executedAt, String result, String message,
			String executedBy) {
	}

	long insertBatch(long gameId, String source, Long memberId, String result, String message);

	void updateBatch(long batchId, String result, String message);

	/** 새 항목. 같은 대상의 확인 대기 항목이 남아 있으면 지우고 새것만 남긴다. */
	void insertItems(long gameId, long batchId, List<NewItem> items);

	public record NewItem(String entityType, Long serverId, String externalId, String changeType, String payload) {
	}

	/** 확인을 기다리는 항목. 캐릭터 먼저, 그다음 서버·시작일 순서는 화면에서 정한다. */
	List<ItemRow> findWaitingItems(long gameId);

	ItemRow findItem(long itemId);

	List<BatchRow> findRecentBatches(long gameId, int limit);

	/** 반영 또는 제외 표시 */
	void markItem(Connection conn, long itemId, String status, Long memberId) throws SQLException;

	Long findCharacterId(Connection conn, long gameId, String externalId) throws SQLException;

	void insertCharacter(Connection conn, long gameId, String externalId, String name, long rarityId, boolean released) throws SQLException;

	int updateCharacter(Connection conn, long gameId, String externalId, String name, boolean released) throws SQLException;

	/** (서버, 배너 ID) 일정을 가진 배너 */
	Long findBannerBySchedule(Connection conn, long serverId, String externalId) throws SQLException;

	/** 배너의 한 서버 일정. 없으면 null. [external_id, confirmed] */
	String[] findSchedule(Connection conn, long bannerId, long serverId) throws SQLException;

	long insertBanner(Connection conn, long gameId, long typeId, long ruleId, String name, String status) throws SQLException;

	void updateBannerName(Connection conn, long bannerId, String name) throws SQLException;

	/** 일정을 넣거나 고친다. */
	void upsertSchedule(Connection conn, long bannerId, long serverId, String externalId, LocalDateTime start, LocalDateTime end, boolean confirmed) throws SQLException;

	int countPickups(Connection conn, long bannerId) throws SQLException;

	int countAvail(Connection conn, long bannerId) throws SQLException;

	void insertPickups(Connection conn, long bannerId, List<long[]> characterIdAndOrder, List<BigDecimal> weights) throws SQLException;

	void insertAvail(Connection conn, long bannerId, List<Long> characterIds) throws SQLException;

	void updateAvailWeight(Connection conn, long bannerId, long characterId, BigDecimal weight) throws SQLException;

	Long findEventId(Connection conn, long gameId, String externalId) throws SQLException;

	/** 확인 대기(PENDING) 상태로 만든다. 관리자가 보상을 넣고 사용(ACTIVE)으로 바꾼다. */
	long insertEvent(Connection conn, long gameId, String externalId, String name) throws SQLException;

	void updateEventName(Connection conn, long eventId, String name) throws SQLException;

	/** 이벤트의 한 서버 일정이 확정인지. 일정이 없으면 null */
	Boolean findEventConfirmed(Connection conn, long eventId, long serverId) throws SQLException;

	/** 일정을 넣거나 고친다. */
	void upsertEventSchedule(Connection conn, long eventId, long serverId, LocalDateTime start, LocalDateTime end,
			boolean confirmed) throws SQLException;
}
