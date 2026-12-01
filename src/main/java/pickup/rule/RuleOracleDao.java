package pickup.rule;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import pickup.banner.BannerDao;
import pickup.banner.BannerOracleDao;
import pickup.common.db.DBUtil;
import pickup.common.db.DataAccessException;

/** {@link RuleDao} 의 Oracle 구현 */
public class RuleOracleDao implements RuleDao {

	private final BannerDao bannerDao = new BannerOracleDao();

	@Override
	public GachaRuleVO findRule(long ruleId) {
		String sql = "SELECT rule_id, name, pity_scope, pity_group_id, pity_rarity_id,"
				+ " pity_start_count, pity_step_rate, description"
				+ " FROM gacha_rule WHERE rule_id = ? AND active = 'Y'";
		GachaRuleVO rule;
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, ruleId);
			try (ResultSet rs = ps.executeQuery()) {
				if (!rs.next()) {
					return null;
				}
				long groupId = rs.getLong("pity_group_id");
				rule = new GachaRuleVO(rs.getLong("rule_id"), rs.getString("name"), rs.getString("pity_scope"),
						rs.wasNull() ? null : groupId, rs.getLong("pity_rarity_id"),
						rs.getInt("pity_start_count"), rs.getBigDecimal("pity_step_rate"),
						rs.getString("description"));
			}
		} catch (SQLException e) {
			throw new DataAccessException("확률 규칙 조회 실패", e);
		}
		rule.getRates().addAll(bannerDao.findRuleRates(ruleId));
		loadGuarantees(rule);
		return rule;
	}

	private void loadGuarantees(GachaRuleVO rule) {
		String sql = "SELECT guarantee_id, seq, kind, trigger_count, rarity_id, distinct_from_prev, description"
				+ " FROM rule_guarantee WHERE rule_id = ? ORDER BY seq";
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, rule.getId());
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					long rarityId = rs.getLong("rarity_id");
					Long rarity = rs.wasNull() ? null : rarityId;
					rule.getGuarantees().add(new RuleGuaranteeVO(rs.getLong("guarantee_id"), rs.getInt("seq"),
							RuleGuaranteeVO.Kind.valueOf(rs.getString("kind")), rs.getInt("trigger_count"),
							rarity, "Y".equals(rs.getString("distinct_from_prev")), rs.getString("description")));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("보장 규칙 조회 실패", e);
		}
	}
}
