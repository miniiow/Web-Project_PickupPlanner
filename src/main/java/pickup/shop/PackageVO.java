package pickup.shop;

import java.util.Map;

import pickup.event.ScheduleVO;

/** 패키지 (package 와 서버별 판매 일정, 구성 재화) */
public class PackageVO {

	/** 기간 한정 */
	public static final String LIMITED = "LIMITED";
	/** 상시 */
	public static final String PERMANENT = "PERMANENT";

	private final Long id;
	private final long gameId;
	private final Long eventId;
	private final String name;
	private final String kind;
	private final long price;
	private final Integer purchaseLimit;
	private final String status;
	private final Map<Long, ScheduleVO> schedules;
	private final Map<Long, Long> items;

	public PackageVO(Long id, long gameId, Long eventId, String name, String kind, long price, Integer purchaseLimit,
			String status, Map<Long, ScheduleVO> schedules, Map<Long, Long> items) {
		this.id = id;
		this.gameId = gameId;
		this.eventId = eventId;
		this.name = name;
		this.kind = kind;
		this.price = price;
		this.purchaseLimit = purchaseLimit;
		this.status = status;
		this.schedules = schedules;
		this.items = items;
	}

	/** 새로 만들 때는 null */
	public Long getId() {
		return id;
	}

	public long getGameId() {
		return gameId;
	}

	/** 함께 파는 이벤트. 없으면 null */
	public Long getEventId() {
		return eventId;
	}

	public String getName() {
		return name;
	}

	public String getKind() {
		return kind;
	}

	public String getKindName() {
		return PERMANENT.equals(kind) ? "상시" : "기간 한정";
	}

	/** 원 */
	public long getPrice() {
		return price;
	}

	/** 제한이 없으면 null */
	public Integer getPurchaseLimit() {
		return purchaseLimit;
	}

	/** EventVO 의 상태 값과 같다. */
	public String getStatus() {
		return status;
	}

	public String getStatusName() {
		return switch (status) {
			case "ACTIVE" -> "사용";
			case "PENDING" -> "확인 대기";
			default -> "사용 안 함";
		};
	}

	public Map<Long, ScheduleVO> getSchedules() {
		return schedules;
	}

	/** 재화 ID → 수량 */
	public Map<Long, Long> getItems() {
		return items;
	}
}
