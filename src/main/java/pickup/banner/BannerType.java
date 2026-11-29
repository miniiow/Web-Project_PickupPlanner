package pickup.banner;

/** 배너 종류 (banner_type 테이블) */
public class BannerType {

	private final long id;
	private final String code;
	private final String name;

	public BannerType(long id, String code, String name) {
		this.id = id;
		this.code = code;
		this.name = name;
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
}
