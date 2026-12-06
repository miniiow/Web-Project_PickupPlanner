package pickup.gacha.engine;

import java.io.Serializable;

import pickup.banner.character.CharacterVO;

/** 한 배너에서 나온 캐릭터 한 명과 나온 횟수(획득 목록) */
public class ObtainedCharacter implements Serializable {

	private static final long serialVersionUID = 1L;

	private final long characterId;
	private final String name;
	private final String rarityName;
	private final int rankNo;
	private final boolean released;
	private String imagePath;
	private boolean pickup;
	private int count;
	private int firstPullNo;

	ObtainedCharacter(CharacterVO character, boolean pickup, int pullNo) {
		this.characterId = character.getId();
		this.name = character.getName();
		this.rarityName = character.getRarityName();
		this.rankNo = character.getRankNo();
		this.released = character.isReleased();
		this.imagePath = character.getImagePath();
		this.pickup = pickup;
		this.firstPullNo = pullNo;
	}

	/** 저장해 둔 값으로 되살린다(회원). */
	ObtainedCharacter(CharacterVO character, boolean pickup, int pullNo, int count) {
		this(character, pickup, pullNo);
		this.count = count;
	}

	void add(CharacterVO character, boolean pickup) {
		count++;
		this.pickup |= pickup;
		if (character.getImagePath() != null) {
			this.imagePath = character.getImagePath();
		}
	}

	/** 화면에 보일 때 지금 이미지 위치로 바꾼다(뽑은 뒤에 이미지를 등록했을 수 있다). */
	public ObtainedCharacter withImagePath(String path) {
		ObtainedCharacter copy = new ObtainedCharacter(this);
		if (path != null) {
			copy.imagePath = path;
		}
		return copy;
	}

	private ObtainedCharacter(ObtainedCharacter other) {
		this.characterId = other.characterId;
		this.name = other.name;
		this.rarityName = other.rarityName;
		this.rankNo = other.rankNo;
		this.released = other.released;
		this.imagePath = other.imagePath;
		this.pickup = other.pickup;
		this.count = other.count;
		this.firstPullNo = other.firstPullNo;
	}

	public long getCharacterId() {
		return characterId;
	}

	public String getName() {
		return name;
	}

	public String getRarityName() {
		return rarityName;
	}

	public int getRankNo() {
		return rankNo;
	}

	public boolean isReleased() {
		return released;
	}

	public String getImagePath() {
		return imagePath;
	}

	public boolean isPickup() {
		return pickup;
	}

	/** 이 배너에서 나온 횟수 */
	public int getCount() {
		return count;
	}

	/** 처음 나온 뽑기 번호 */
	public int getFirstPullNo() {
		return firstPullNo;
	}
}
