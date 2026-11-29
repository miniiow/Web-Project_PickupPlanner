package pickup.banner.admin;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 관리자 배너 목록의 한 줄 */
public class AdminBannerRow {

	private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

	private final long id;
	private final String name;
	private final String typeName;
	private final String status;
	private final LocalDateTime startAt;
	private final LocalDateTime endAt;
	private final boolean confirmed;
	private final int pickupCount;
	private final int availCount;

	public AdminBannerRow(long id, String name, String typeName, String status, LocalDateTime startAt,
			LocalDateTime endAt, boolean confirmed, int pickupCount, int availCount) {
		this.id = id;
		this.name = name;
		this.typeName = typeName;
		this.status = status;
		this.startAt = startAt;
		this.endAt = endAt;
		this.confirmed = confirmed;
		this.pickupCount = pickupCount;
		this.availCount = availCount;
	}

	public long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getTypeName() {
		return typeName;
	}

	public String getStatus() {
		return status;
	}

	/** 기준 서버 일정. 기준 서버 일정이 없으면 빈 글자 */
	public String getStartText() {
		return startAt == null ? "" : startAt.format(FORMAT);
	}

	public String getEndText() {
		return endAt == null ? "" : endAt.format(FORMAT);
	}

	public boolean isConfirmed() {
		return confirmed;
	}

	public boolean isHasSchedule() {
		return startAt != null;
	}

	public int getPickupCount() {
		return pickupCount;
	}

	public int getAvailCount() {
		return availCount;
	}
}
