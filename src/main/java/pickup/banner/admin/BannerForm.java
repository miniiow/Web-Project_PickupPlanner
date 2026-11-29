package pickup.banner.admin;

import java.util.ArrayList;
import java.util.List;

/** 배너 등록·수정(F-43) 입력값 */
public class BannerForm {

	public static final List<String> STATUSES = List.of("ACTIVE", "PENDING", "INACTIVE");

	private Long id;
	private long gameId;
	private Long typeId;
	private Long ruleId;
	private String name = "";
	private String note = "";
	private String status = "ACTIVE";
	private final List<ScheduleForm> schedules = new ArrayList<>();

	/** 새 배너이면 null */
	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public boolean isNew() {
		return id == null;
	}

	public long getGameId() {
		return gameId;
	}

	public void setGameId(long gameId) {
		this.gameId = gameId;
	}

	public Long getTypeId() {
		return typeId;
	}

	public void setTypeId(Long typeId) {
		this.typeId = typeId;
	}

	public Long getRuleId() {
		return ruleId;
	}

	public void setRuleId(Long ruleId) {
		this.ruleId = ruleId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name == null ? "" : name.trim();
	}

	public String getNote() {
		return note;
	}

	public void setNote(String note) {
		this.note = note == null ? "" : note.trim();
	}

	/** ACTIVE: 사용자 화면에 보임, PENDING: 가져와서 확인 전, INACTIVE: 사용하지 않음 */
	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public List<ScheduleForm> getSchedules() {
		return schedules;
	}
}
