package pickup.banner.admin;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 배너 수정 화면의 서버 한 곳 일정. 날짜는 HTML datetime-local 형식(yyyy-MM-ddTHH:mm)의 글자로 둔다. */
public class ScheduleForm {

	public static final DateTimeFormatter INPUT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

	private final long serverId;
	private final String serverName;
	private final boolean baseServer;
	private String start = "";
	private String end = "";
	private boolean confirmed;
	private String externalId = "";

	public ScheduleForm(long serverId, String serverName, boolean baseServer) {
		this.serverId = serverId;
		this.serverName = serverName;
		this.baseServer = baseServer;
	}

	public long getServerId() {
		return serverId;
	}

	public String getServerName() {
		return serverName;
	}

	public boolean isBaseServer() {
		return baseServer;
	}

	public String getStart() {
		return start;
	}

	public void setStart(String start) {
		this.start = start == null ? "" : start.trim();
	}

	public void setStartAt(LocalDateTime value) {
		this.start = value == null ? "" : value.format(INPUT);
	}

	public String getEnd() {
		return end;
	}

	public void setEnd(String end) {
		this.end = end == null ? "" : end.trim();
	}

	public void setEndAt(LocalDateTime value) {
		this.end = value == null ? "" : value.format(INPUT);
	}

	public boolean isConfirmed() {
		return confirmed;
	}

	public void setConfirmed(boolean confirmed) {
		this.confirmed = confirmed;
	}

	public String getExternalId() {
		return externalId;
	}

	public void setExternalId(String externalId) {
		this.externalId = externalId == null ? "" : externalId.trim();
	}

	/** 이 서버 일정을 입력했는지(시작, 종료, 배너 ID 중 하나라도) */
	public boolean isFilled() {
		return !start.isEmpty() || !end.isEmpty() || !externalId.isEmpty();
	}
}
