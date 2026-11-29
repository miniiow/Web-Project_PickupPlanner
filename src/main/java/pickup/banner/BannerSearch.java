package pickup.banner;

/** 배너 목록(F-59)의 검색 조건 */
public class BannerSearch {

	private long gameId;
	private long serverId;
	private Long typeId;
	private String keyword;
	private BannerSummary.Period period;
	private int page = 1;

	public long getGameId() {
		return gameId;
	}

	public void setGameId(long gameId) {
		this.gameId = gameId;
	}

	public long getServerId() {
		return serverId;
	}

	public void setServerId(long serverId) {
		this.serverId = serverId;
	}

	/** 배너 종류. null 이면 전체 */
	public Long getTypeId() {
		return typeId;
	}

	public void setTypeId(Long typeId) {
		this.typeId = typeId;
	}

	/** 배너 이름 또는 픽업 캐릭터 이름. null 이면 전체 */
	public String getKeyword() {
		return keyword;
	}

	public void setKeyword(String keyword) {
		this.keyword = keyword;
	}

	/** 진행 중, 예정, 종료. null 이면 전체 */
	public BannerSummary.Period getPeriod() {
		return period;
	}

	public void setPeriod(BannerSummary.Period period) {
		this.period = period;
	}

	public int getPage() {
		return page;
	}

	public void setPage(int page) {
		this.page = Math.max(1, page);
	}
}
