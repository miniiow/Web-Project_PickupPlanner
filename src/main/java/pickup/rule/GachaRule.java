package pickup.rule;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** 확률·천장 규칙 (gacha_rule + rule_rate + rule_guarantee) */
public class GachaRule {

	public static final String SCOPE_GROUP = "GROUP";
	public static final String SCOPE_BANNER = "BANNER";

	private final long id;
	private final String name;
	private final String pityScope;
	private final Long pityGroupId;
	private final long pityRarityId;
	private final int pityStartCount;
	private final BigDecimal pityStepRate;
	private final String description;
	private final List<RuleRate> rates = new ArrayList<>();
	private final List<RuleGuarantee> guarantees = new ArrayList<>();

	public GachaRule(long id, String name, String pityScope, Long pityGroupId, long pityRarityId,
			int pityStartCount, BigDecimal pityStepRate, String description) {
		this.id = id;
		this.name = name;
		this.pityScope = pityScope;
		this.pityGroupId = pityGroupId;
		this.pityRarityId = pityRarityId;
		this.pityStartCount = pityStartCount;
		this.pityStepRate = pityStepRate;
		this.description = description;
	}

	public long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	/** GROUP: 묶음 안의 배너가 천장을 공유, BANNER: 배너마다 따로 */
	public String getPityScope() {
		return pityScope;
	}

	public boolean isGroupScope() {
		return SCOPE_GROUP.equals(pityScope);
	}

	public Long getPityGroupId() {
		return pityGroupId;
	}

	public long getPityRarityId() {
		return pityRarityId;
	}

	public int getPityStartCount() {
		return pityStartCount;
	}

	public BigDecimal getPityStepRate() {
		return pityStepRate;
	}

	public String getDescription() {
		return description;
	}

	/** 높은 등급부터 */
	public List<RuleRate> getRates() {
		return rates;
	}

	/** seq 순서 */
	public List<RuleGuarantee> getGuarantees() {
		return guarantees;
	}

	public RuleRate rateOf(long rarityId) {
		for (RuleRate rate : rates) {
			if (rate.getRarityId() == rarityId) {
				return rate;
			}
		}
		return null;
	}

	public BigDecimal getRateSum() {
		BigDecimal sum = BigDecimal.ZERO;
		for (RuleRate rate : rates) {
			sum = sum.add(rate.getBaseRate());
		}
		return sum;
	}
}
