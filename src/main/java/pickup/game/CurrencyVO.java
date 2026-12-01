package pickup.game;

/** 재화 종류 (currency 테이블) */
public class CurrencyVO {

	private final long id;
	private final String code;
	private final String name;
	private final int sortOrder;

	public CurrencyVO(long id, String code, String name, int sortOrder) {
		this.id = id;
		this.code = code;
		this.name = name;
		this.sortOrder = sortOrder;
	}

	public long getId() {
		return id;
	}

	public String getCode() {
		return code;
	}

	public String getName() {
		return name;
	}

	public int getSortOrder() {
		return sortOrder;
	}
}
