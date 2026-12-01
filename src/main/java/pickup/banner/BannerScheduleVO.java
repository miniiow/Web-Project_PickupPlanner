package pickup.banner;

import java.time.LocalDateTime;

import pickup.common.util.DateText;

/** 배너의 서버별 일정 (banner_schedule 테이블) */
public class BannerScheduleVO {

	private final String serverCode;
	private final String serverName;
	private final boolean baseServer;
	private final LocalDateTime startAt;
	private final LocalDateTime endAt;
	private final boolean confirmed;

	public BannerScheduleVO(String serverCode, String serverName, boolean baseServer,
			LocalDateTime startAt, LocalDateTime endAt, boolean confirmed) {
		this.serverCode = serverCode;
		this.serverName = serverName;
		this.baseServer = baseServer;
		this.startAt = startAt;
		this.endAt = endAt;
		this.confirmed = confirmed;
	}

	public String getServerCode() {
		return serverCode;
	}

	public String getServerName() {
		return serverName;
	}

	public boolean isBaseServer() {
		return baseServer;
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
}
