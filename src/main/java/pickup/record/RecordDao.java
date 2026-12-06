package pickup.record;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import pickup.common.util.DateText;
import pickup.common.util.Option;

/** 시뮬레이션 기록(sim_record, sim_result). 조회·삭제는 항상 본인 것만 한다(Sec-001). */
public interface RecordDao {

	public record RecordRow(long id, long gameId, String gameName, long bannerId, String bannerName,
			LocalDateTime drawnAt, int pullCount, int startMissCount, int startPullCount, String mode,
			int topCount, int pickupCount) {

		public String drawnText() {
			return DateText.of(drawnAt);
		}
	}

	public record ResultRow(int seq, String name, String rarityName, int rankNo, boolean pickup, boolean released,
			String imagePath) {
	}

	/** 통계용: 기록 순서대로의 결과 한 건 */
	public record Draw(long recordId, int startMissCount, boolean top) {
	}

	/** 등급별 횟수와 이름 */
	public record RarityCount(long rarityId, String rarityName, int rankNo, int count) {
	}

	void insert(Connection conn, long memberId, RecordDraft draft) throws SQLException;

	int count(long memberId);

	/** 최근에 뽑은 것부터 */
	List<RecordRow> findByMember(long memberId, int offset, int size);

	/** 본인의 기록이 아니거나 없으면 null */
	RecordRow find(long memberId, long recordId);

	List<ResultRow> findResults(long recordId);

	/** 지웠으면 true */
	boolean delete(long memberId, long recordId);

	/** 이 회원의 기록이 있는 배너 종류. id 는 banner_type_id */
	List<Option> findRecordedTypes(long memberId);

	/** 배너 종류의 결과를 뽑은 순서대로 */
	List<Draw> findDraws(long memberId, long bannerTypeId);

	List<RarityCount> countByRarity(long memberId, long bannerTypeId);
}
