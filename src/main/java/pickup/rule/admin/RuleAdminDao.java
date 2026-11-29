package pickup.rule.admin;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

import pickup.common.util.Option;

/** 확률·천장 규칙(F-45): gacha_rule, rule_rate, rule_guarantee, pity_group */
public interface RuleAdminDao {

	/** 규칙 목록의 한 줄 */
	public record RuleRow(long id, String name, String pityScope, String groupName, String pityRarityName,
			int pityStartCount, BigDecimal pityStepRate, BigDecimal rateSum, int guaranteeCount, int bannerCount,
			String defaultFor, boolean active) {

		/** 등급별 확률 합이 100 인지 */
		public boolean rateOk() {
			return rateSum != null && rateSum.compareTo(BigDecimal.valueOf(100)) == 0;
		}

		public String rateSumText() {
			return rateSum == null ? "0" : rateSum.stripTrailingZeros().toPlainString();
		}

		public String stepText() {
			return pityStepRate == null ? "0" : pityStepRate.stripTrailingZeros().toPlainString();
		}
	}

	List<RuleRow> findRules(long gameId);

	List<Option> findRuleOptions(long gameId);

	/** 규칙의 게임. 없으면 null */
	Long findGameId(long ruleId);

	/** 저장된 규칙을 폼에 채운다. 폼의 rates 에는 게임의 등급 줄이 미리 있어야 한다. */
	void loadForm(long ruleId, RuleForm form);

	/** 확인을 마친 값으로 저장한다. 확률과 보장은 지우고 다시 넣는다. */
	long save(RuleForm form, int startCount, BigDecimal stepRate, List<BigDecimal[]> rates, List<Object[]> guarantees) throws SQLException;

	/** 배너나 배너 종류가 쓰고 있으면 FK 오류(ORA-02292)가 난다. */
	void delete(long ruleId, long gameId) throws SQLException;
}
