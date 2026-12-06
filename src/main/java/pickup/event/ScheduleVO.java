package pickup.event;

import java.time.LocalDateTime;

import pickup.common.util.DateText;

/** 이벤트·패키지의 서버별 일정 (event_schedule, package_schedule) */
public class ScheduleVO {

	private final long serverId;
	private final LocalDateTime startAt;
	private final LocalDateTime endAt;
	private final boolean confirmed;

	public ScheduleVO(long serverId, LocalDateTime startAt, LocalDateTime endAt, boolean confirmed) {
		this.serverId = serverId;
		this.startAt = startAt;
		this.endAt = endAt;
		this.confirmed = confirmed;
	}

	public long getServerId() {
		return serverId;
	}

	public LocalDateTime getStartAt() {
		return startAt;
	}

	/** 상시 패키지는 null 일 수 있다. */
	public LocalDateTime getEndAt() {
		return endAt;
	}

	public String getStartText() {
		return DateText.of(startAt);
	}

	public String getEndText() {
		return DateText.of(endAt);
	}

	/** 확정이 아니면 중국 일정으로 계산한 예상 일정이다. */
	public boolean isConfirmed() {
		return confirmed;
	}
}
