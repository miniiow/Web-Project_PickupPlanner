package pickup.event;

import java.util.Map;

/** 이벤트 (game_event 와 서버별 일정, 보상) */
public class EventVO {

	/** 가져온 뒤 확인하지 않음 */
	public static final String PENDING = "PENDING";
	public static final String ACTIVE = "ACTIVE";
	public static final String INACTIVE = "INACTIVE";

	private final Long id;
	private final long gameId;
	private final String name;
	private final String status;
	private final Map<Long, ScheduleVO> schedules;
	private final Map<Long, Long> rewards;

	public EventVO(Long id, long gameId, String name, String status, Map<Long, ScheduleVO> schedules,
			Map<Long, Long> rewards) {
		this.id = id;
		this.gameId = gameId;
		this.name = name;
		this.status = status;
		this.schedules = schedules;
		this.rewards = rewards;
	}

	/** 새로 만들 때는 null */
	public Long getId() {
		return id;
	}

	public long getGameId() {
		return gameId;
	}

	public String getName() {
		return name;
	}

	public String getStatus() {
		return status;
	}

	public String getStatusName() {
		return switch (status) {
			case ACTIVE -> "사용";
			case PENDING -> "확인 대기";
			default -> "사용 안 함";
		};
	}

	/** 서버 ID → 일정 */
	public Map<Long, ScheduleVO> getSchedules() {
		return schedules;
	}

	/** 재화 ID → 보상 수량 */
	public Map<Long, Long> getRewards() {
		return rewards;
	}
}
