package pickup.banner;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import pickup.banner.character.CharacterVO;
import pickup.common.util.DateText;

/** 배너 목록(F-59)의 한 줄. 일정은 기준 서버의 일정이다. */
public class BannerSummaryVO {

	/** 배너 기간과 지금 시각을 비교한 상태 */
	public enum Period {
		CURRENT("진행 중"), UPCOMING("예정"), ENDED("종료");

		private final String label;

		Period(String label) {
			this.label = label;
		}

		public String getLabel() {
			return label;
		}
	}

	private final long id;
	private final String name;
	private final String note;
	private final String typeCode;
	private final String typeName;
	private final LocalDateTime startAt;
	private final LocalDateTime endAt;
	private final boolean confirmed;
	private Period period;
	private String imagePath;
	private final List<CharacterVO> pickups = new ArrayList<>();

	public BannerSummaryVO(long id, String name, String note, String typeCode, String typeName,
			LocalDateTime startAt, LocalDateTime endAt, boolean confirmed) {
		this.id = id;
		this.name = name;
		this.note = note;
		this.typeCode = typeCode;
		this.typeName = typeName;
		this.startAt = startAt;
		this.endAt = endAt;
		this.confirmed = confirmed;
	}

	public long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getNote() {
		return note;
	}

	public String getTypeCode() {
		return typeCode;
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

	/** 일정이 확정인지(true), 중국 서버 기준 예상인지(false) */
	public boolean isConfirmed() {
		return confirmed;
	}

	public Period getPeriod() {
		return period;
	}

	public void setPeriod(Period period) {
		this.period = period;
	}

	/** 이미지 폴더 안의 위치. 등록한 이미지가 없으면 null */
	public String getImagePath() {
		return imagePath;
	}

	public void setImagePath(String imagePath) {
		this.imagePath = imagePath;
	}

	public List<CharacterVO> getPickups() {
		return pickups;
	}
}
