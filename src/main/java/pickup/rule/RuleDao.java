package pickup.rule;

/** 확률·천장 규칙 조회 */
public interface RuleDao {

	/** 사용 중인 규칙과 등급별 확률, 보장. 없으면 null */
	GachaRuleVO findRule(long ruleId);
}
