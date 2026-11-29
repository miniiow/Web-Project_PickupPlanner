package pickup.rule.admin;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import pickup.common.db.DBUtil;
import pickup.common.db.Sql;
import pickup.common.util.Option;

/** {@link RuleAdminDao} 의 Oracle 구현 */
public class RuleAdminOracleDao implements RuleAdminDao {

	@Override
	public List<RuleRow> findRules(long gameId) {
		String sql = "SELECT r.rule_id, r.name, r.pity_scope, g.name AS group_name, ra.name AS rarity_name,"
				+ " r.pity_start_count, r.pity_step_rate, r.active,"
				+ " (SELECT NVL(SUM(base_rate), 0) FROM rule_rate x WHERE x.rule_id = r.rule_id) AS rate_sum,"
				+ " (SELECT COUNT(*) FROM rule_guarantee x WHERE x.rule_id = r.rule_id) AS guarantees,"
				+ " (SELECT COUNT(*) FROM banner x WHERE x.rule_id = r.rule_id) AS banners,"
				+ " (SELECT LISTAGG(t.name, ', ') WITHIN GROUP (ORDER BY t.banner_type_id) FROM banner_type t"
				+ "   WHERE t.default_rule_id = r.rule_id) AS default_for"
				+ " FROM gacha_rule r"
				+ " LEFT JOIN pity_group g ON g.pity_group_id = r.pity_group_id"
				+ " JOIN rarity ra ON ra.rarity_id = r.pity_rarity_id"
				+ " WHERE r.game_id = ? ORDER BY r.rule_id";
		return Sql.query(sql, rs -> new RuleRow(rs.getLong("rule_id"), rs.getString("name"), rs.getString("pity_scope"),
				rs.getString("group_name"), rs.getString("rarity_name"), rs.getInt("pity_start_count"),
				rs.getBigDecimal("pity_step_rate"), rs.getBigDecimal("rate_sum"), rs.getInt("guarantees"),
				rs.getInt("banners"), rs.getString("default_for"), "Y".equals(rs.getString("active"))), gameId);
	}

	@Override
	public List<Option> findRuleOptions(long gameId) {
		return Sql.query("SELECT rule_id, name FROM gacha_rule WHERE game_id = ? ORDER BY rule_id",
				rs -> new Option(rs.getLong(1), rs.getString(2)), gameId);
	}

	@Override
	public Long findGameId(long ruleId) {
		List<Long> list = Sql.query("SELECT game_id FROM gacha_rule WHERE rule_id = ?", rs -> rs.getLong(1), ruleId);
		return list.isEmpty() ? null : list.get(0);
	}

	@Override
	public void loadForm(long ruleId, RuleForm form) {
		Sql.query("SELECT name, description, active, pity_scope, pity_group_id, pity_rarity_id, pity_start_count,"
				+ " pity_step_rate FROM gacha_rule WHERE rule_id = ?", rs -> {
					form.setId(ruleId);
					form.setName(rs.getString("name"));
					form.setDescription(rs.getString("description"));
					form.setActive("Y".equals(rs.getString("active")));
					form.setPityScope(rs.getString("pity_scope"));
					form.setPityGroupId(Sql.nullableLong(rs, "pity_group_id"));
					form.setPityRarityId(rs.getLong("pity_rarity_id"));
					form.setPityStartCount(String.valueOf(rs.getInt("pity_start_count")));
					form.setPityStepRate(rs.getBigDecimal("pity_step_rate").stripTrailingZeros().toPlainString());
					return null;
				}, ruleId);
		Sql.query("SELECT rarity_id, base_rate, share_rate FROM rule_rate WHERE rule_id = ?", rs -> {
			for (RuleForm.RateLine line : form.getRates()) {
				if (line.getRarityId() == rs.getLong("rarity_id")) {
					line.setBaseRate(rs.getBigDecimal("base_rate").stripTrailingZeros().toPlainString());
					line.setShareRate(rs.getBigDecimal("share_rate").stripTrailingZeros().toPlainString());
				}
			}
			return null;
		}, ruleId);
		Sql.query("SELECT kind, trigger_count, rarity_id, distinct_from_prev, description FROM rule_guarantee"
				+ " WHERE rule_id = ? ORDER BY seq", rs -> {
					RuleForm.GuaranteeLine line = new RuleForm.GuaranteeLine();
					line.setKind(rs.getString("kind"));
					line.setTriggerCount(String.valueOf(rs.getInt("trigger_count")));
					line.setRarityId(Sql.nullableLong(rs, "rarity_id"));
					line.setDistinct("Y".equals(rs.getString("distinct_from_prev")));
					line.setDescription(rs.getString("description"));
					form.getGuarantees().add(line);
					return null;
				}, ruleId);
	}

	@Override
	public long save(RuleForm form, int startCount, BigDecimal stepRate, List<BigDecimal[]> rates,
			List<Object[]> guarantees) throws SQLException {
		try (Connection conn = DBUtil.getConnection()) {
			conn.setAutoCommit(false);
			try {
				Long groupId = null;
				if ("GROUP".equals(form.getPityScope())) {
					groupId = form.getPityGroupId();
					if (groupId == null) {
						groupId = Sql.insert(conn, "INSERT INTO pity_group (game_id, code, name) VALUES (?, ?, ?)",
								"pity_group_id", form.getGameId(), form.getNewGroupCode(), form.getNewGroupName());
					}
				}
				long ruleId;
				if (form.isNew()) {
					ruleId = Sql.insert(conn, "INSERT INTO gacha_rule (game_id, name, pity_scope, pity_group_id,"
							+ " pity_rarity_id, pity_start_count, pity_step_rate, description, active)"
							+ " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)", "rule_id",
							form.getGameId(), form.getName(), form.getPityScope(), groupId, form.getPityRarityId(),
							startCount, stepRate, emptyToNull(form.getDescription()), form.isActive());
				} else {
					ruleId = form.getId();
					Sql.update(conn, "UPDATE gacha_rule SET name = ?, pity_scope = ?, pity_group_id = ?, pity_rarity_id = ?,"
							+ " pity_start_count = ?, pity_step_rate = ?, description = ?, active = ?"
							+ " WHERE rule_id = ? AND game_id = ?",
							form.getName(), form.getPityScope(), groupId, form.getPityRarityId(), startCount, stepRate,
							emptyToNull(form.getDescription()), form.isActive(), ruleId, form.getGameId());
					Sql.update(conn, "DELETE FROM rule_rate WHERE rule_id = ?", ruleId);
					Sql.update(conn, "DELETE FROM rule_guarantee WHERE rule_id = ?", ruleId);
				}
				for (int i = 0; i < form.getRates().size(); i++) {
					BigDecimal[] rate = rates.get(i);
					Sql.update(conn, "INSERT INTO rule_rate (rule_id, rarity_id, base_rate, share_rate) VALUES (?, ?, ?, ?)",
							ruleId, form.getRates().get(i).getRarityId(), rate[0], rate[1]);
				}
				int seq = 1;
				for (Object[] g : guarantees) {
					Sql.update(conn, "INSERT INTO rule_guarantee (rule_id, seq, kind, trigger_count, rarity_id,"
							+ " distinct_from_prev, description) VALUES (?, ?, ?, ?, ?, ?, ?)",
							ruleId, seq++, g[0], g[1], g[2], g[3], g[4]);
				}
				conn.commit();
				return ruleId;
			} catch (SQLException | RuntimeException e) {
				conn.rollback();
				throw e;
			}
		}
	}

	@Override
	public void delete(long ruleId, long gameId) throws SQLException {
		try (Connection conn = DBUtil.getConnection()) {
			conn.setAutoCommit(false);
			try {
				Sql.update(conn, "DELETE FROM rule_rate WHERE rule_id = ?", ruleId);
				Sql.update(conn, "DELETE FROM rule_guarantee WHERE rule_id = ?", ruleId);
				Sql.update(conn, "DELETE FROM gacha_rule WHERE rule_id = ? AND game_id = ?", ruleId, gameId);
				conn.commit();
			} catch (SQLException | RuntimeException e) {
				conn.rollback();
				throw e;
			}
		}
	}

	private static String emptyToNull(String value) {
		return value == null || value.isEmpty() ? null : value;
	}
}
