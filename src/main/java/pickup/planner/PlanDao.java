package pickup.planner;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import pickup.common.util.DateText;

/** 저장한 재화 계획(F-32~F-34). 입력값만 저장하고, 불러오면 최신 데이터로 다시 계산한다. */
public interface PlanDao {

	public record PlanRow(long id, String name, String gameName, String bannerName, LocalDateTime createdAt) {

		public String createdText() {
			return DateText.of(createdAt);
		}
	}

	void insert(long memberId, String name, PlanInput input) throws SQLException;

	/** 최근에 저장한 것부터 */
	List<PlanRow> findByMember(long memberId);

	/** 본인의 계획이 아니거나 없으면 null */
	PlanInput find(long memberId, long planId);
}
