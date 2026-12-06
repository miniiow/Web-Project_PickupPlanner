package pickup.game;

/** 재화 종류 (currency 테이블) */
public class CurrencyVO {

	private final long id;
	private final String code;
	private final String name;
	private final int sortOrder;
	private final String imagePath;

	public CurrencyVO(long id, String code, String name, int sortOrder, String imagePath) {
		this.id = id;
		this.code = code;
		this.name = name;
		this.sortOrder = sortOrder;
		this.imagePath = imagePath;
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

	/** 이미지 폴더 안의 위치. 등록한 이미지가 없으면 null */
	public String getImagePath() {
		return imagePath;
	}
}
