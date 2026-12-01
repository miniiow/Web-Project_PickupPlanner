package pickup.game;

/** 게임 서버 (server 테이블). base 는 일정의 기준 서버(명일방주는 한국 서버)이다. */
public class ServerVO {

	private final long id;
	private final String code;
	private final String name;
	private final boolean base;

	public ServerVO(long id, String code, String name, boolean base) {
		this.id = id;
		this.code = code;
		this.name = name;
		this.base = base;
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

	public boolean isBase() {
		return base;
	}
}
