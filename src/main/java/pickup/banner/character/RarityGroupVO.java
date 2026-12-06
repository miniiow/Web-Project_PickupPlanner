package pickup.banner.character;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 출현 목록 화면(F-60)에서 등급 하나에 속한 캐릭터들 */
public class RarityGroupVO {

	private final long rarityId;
	private final String rarityName;
	private final int rankNo;
	private final BigDecimal baseRate;
	private final BigDecimal shareRate;
	private final List<CharacterVO> pickups = new ArrayList<>();
	private final List<CharacterVO> others = new ArrayList<>();

	public RarityGroupVO(long rarityId, String rarityName, int rankNo, BigDecimal baseRate, BigDecimal shareRate) {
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

	public List<CharacterVO> getPickups() {
		return pickups;
	}

	public List<CharacterVO> getOthers() {
		return others;
	}

	/** 가중치가 없는 보통 캐릭터 한 명. 화면의 "1명당 확률"에 쓴다. 모두 가중치가 있으면 첫 번째 */
	public CharacterVO getNormalOther() {
		for (CharacterVO other : others) {
			if (other.getWeight().compareTo(BigDecimal.ONE) == 0) {
				return other;
			}
		}
		return others.isEmpty() ? null : others.get(0);
	}

	public int getTotalCount() {
		return pickups.size() + others.size();
	}
}
