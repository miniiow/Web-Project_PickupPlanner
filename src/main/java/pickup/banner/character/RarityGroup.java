package pickup.banner.character;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 출현 목록 화면(F-60)에서 등급 하나에 속한 캐릭터들 */
public class RarityGroup {

	private final long rarityId;
	private final String rarityName;
	private final int rankNo;
	private final BigDecimal baseRate;
	private final BigDecimal shareRate;
	private final List<CharacterInfo> pickups = new ArrayList<>();
	private final List<CharacterInfo> others = new ArrayList<>();

	public RarityGroup(long rarityId, String rarityName, int rankNo, BigDecimal baseRate, BigDecimal shareRate) {
		this.rarityId = rarityId;
		this.rarityName = rarityName;
		this.rankNo = rankNo;
		this.baseRate = baseRate;
		this.shareRate = shareRate;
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

	/** 등급 확률(%). 규칙에 이 등급이 없으면 null */
	public BigDecimal getBaseRate() {
		return baseRate;
	}

	public BigDecimal getShareRate() {
		return shareRate;
	}

	public List<CharacterInfo> getPickups() {
		return pickups;
	}

	public List<CharacterInfo> getOthers() {
		return others;
	}

	public int getTotalCount() {
		return pickups.size() + others.size();
	}
}
