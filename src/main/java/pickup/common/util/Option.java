package pickup.common.util;

/** 선택 목록의 한 항목 */
public class Option {

	private final long id;
	private final String name;

	public Option(long id, String name) {
		this.id = id;
		this.name = name;
	}

	public long getId() {
		return id;
	}

	public String getName() {
		return name;
	}
}
