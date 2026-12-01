package pickup.rule;

import java.math.BigDecimal;

/** 규칙의 등급별 기본 확률과 픽업 몫 (rule_rate 테이블) */
public class RuleRateVO {

	private final long rarityId;
	private final String rarityName;
	private final int rankNo;
	private final BigDecimal baseRate;
	private final BigDecimal shareRate;

	public RuleRateVO(long rarityId, String rarityName, int rankNo, BigDecimal baseRate, BigDecimal shareRate) {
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

	/** 이 등급이 나올 확률(%) */
	public BigDecimal getBaseRate() {
		return baseRate;
	}

	/** 이 등급 안에서 픽업 캐릭터가 나올 몫(%) */
	public BigDecimal getShareRate() {
		return shareRate;
	}
}
