package pickup.gacha.engine;

import java.io.Serializable;
import java.util.List;

import pickup.banner.character.CharacterVO;

/** 뽑기 1회의 결과 */
public class PullResult implements Serializable {

	private static final long serialVersionUID = 1L;

	/** 이 뽑기와 함께 추가로 받은 캐릭터(BONUS_ONCE) */
	public record Bonus(long characterId, String name, String rarityName, int rankNo, String imagePath,
			String description) implements Serializable {
	}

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
	private final List<Bonus> bonuses;

	PullResult(int pullNo, CharacterVO character, boolean pickup, boolean top, String guarantee, List<Bonus> bonuses) {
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
		this.bonuses = List.copyOf(bonuses);
	}

	/** 추가로 받은 캐릭터. 없으면 빈 목록 */
	public List<Bonus> getBonuses() {
		return bonuses == null ? List.of() : bonuses;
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
