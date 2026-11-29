package pickup.gacha.engine;

import java.io.Serializable;

import pickup.banner.character.CharacterInfo;

/** 뽑기 1회의 결과 */
public class PullResult implements Serializable {

	private static final long serialVersionUID = 1L;

	private final int pullNo;
	private final long characterId;
	private final String name;
	private final long rarityId;
	private final String rarityName;
	private final int rankNo;
	private final boolean released;
	private final boolean pickup;
	private final boolean top;
	private final String guarantee;
	private final String imagePath;

	PullResult(int pullNo, CharacterInfo character, boolean pickup, boolean top, String guarantee) {
		this.pullNo = pullNo;
		this.characterId = character.getId();
		this.name = character.getName();
		this.rarityId = character.getRarityId();
		this.rarityName = character.getRarityName();
		this.rankNo = character.getRankNo();
		this.released = character.isReleased();
		this.pickup = pickup;
		this.top = top;
		this.guarantee = guarantee;
		this.imagePath = character.getImagePath();
	}

	/** 이 배너에서 몇 번째 뽑기인지 */
	public int getPullNo() {
		return pullNo;
	}

	public long getCharacterId() {
		return characterId;
	}

	public String getName() {
		return name;
	}

	public long getRarityId() {
		return rarityId;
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

	public boolean isPickup() {
		return pickup;
	}

	/** 천장 등급(명일방주는 6성)인지 */
	public boolean isTop() {
		return top;
	}

	/** 캐릭터 이미지 위치(F-17). 없으면 null 이고 화면은 기본 이미지를 쓴다. */
	public String getImagePath() {
		return imagePath;
	}

	/** 보장으로 정해졌으면 그 보장의 설명, 아니면 null */
	public String getGuarantee() {
		return guarantee;
	}
}
