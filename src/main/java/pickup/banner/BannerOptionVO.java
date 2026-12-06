package pickup.banner;

import java.time.LocalDateTime;

import pickup.common.util.DateText;

/** 선택 목록의 배너 하나. 일정은 기준 서버(한국) 일정이다. */
public class BannerOptionVO {

	private final long id;
	private final String name;
	private final String typeName;
	private final LocalDateTime startAt;
	private final LocalDateTime endAt;
	private final boolean confirmed;
	private final String imagePath;

	public BannerOptionVO(long id, String name, String typeName, LocalDateTime startAt, LocalDateTime endAt,
			boolean confirmed, String imagePath) {
		this.id = id;
		this.name = name;
		this.typeName = typeName;
		this.startAt = startAt;
		this.endAt = endAt;
		this.confirmed = confirmed;
		this.imagePath = imagePath;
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

	public LocalDateTime getStartAt() {
		return startAt;
	}

	public LocalDateTime getEndAt() {
		return endAt;
	}

	public String getStartText() {
		return DateText.of(startAt);
	}

	public String getEndText() {
		return DateText.of(endAt);
	}

	public boolean isConfirmed() {
		return confirmed;
	}

	public String getImagePath() {
		return imagePath;
	}
}
