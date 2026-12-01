package pickup.game;

/** 게임 (game 테이블) */
public class GameVO {

	private final long id;
	private final String code;
	private final String name;

	public GameVO(long id, String code, String name) {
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
