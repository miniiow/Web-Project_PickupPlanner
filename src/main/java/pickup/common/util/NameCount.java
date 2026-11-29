package pickup.common.util;

/** 화면에 보일 이름과 값 한 쌍(등급별 횟수, 보장 상태 등) */
public class NameCount {

	private final String name;
	private final String value;
	private final int rankNo;

	public NameCount(String name, String value, int rankNo) {
		this.name = name;
		this.value = value;
		this.rankNo = rankNo;
	}

	public String getName() {
		return name;
	}

	public String getValue() {
		return value;
	}

	public int getRankNo() {
		return rankNo;
	}
}
