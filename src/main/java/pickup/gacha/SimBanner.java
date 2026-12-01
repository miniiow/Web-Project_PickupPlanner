package pickup.gacha;

import pickup.banner.BannerDetailVO;
import pickup.rule.GachaRuleVO;
import pickup.rule.RuleRateVO;

/** 시뮬레이터에서 쓰는 배너: 출현 목록, 규칙, 뽑기를 할 수 없는 이유 */
public class SimBanner {

	private final BannerDetailVO detail;
	private final GachaRuleVO rule;
	private final String problem;

	public SimBanner(BannerDetailVO detail, GachaRuleVO rule, String problem) {
		this.detail = detail;
		this.rule = rule;
		this.problem = problem;
	}

	public BannerDetailVO getDetail() {
		return detail;
	}

	public GachaRuleVO getRule() {
		return rule;
	}

	/** 뽑기를 할 수 없으면 그 이유, 할 수 있으면 null */
	public String getProblem() {
		return problem;
	}

	public boolean isPullable() {
		return problem == null;
	}

	/** 천장 등급 이름(명일방주는 6성) */
	public String getPityRarityName() {
		if (rule == null) {
			return null;
		}
		RuleRateVO rate = rule.rateOf(rule.getPityRarityId());
		return rate == null ? null : rate.getRarityName();
	}
}
