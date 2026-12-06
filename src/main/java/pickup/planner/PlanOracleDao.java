package pickup.planner;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import pickup.common.db.DBUtil;
import pickup.common.db.Sql;

/** {@link PlanDao} 의 Oracle 구현 */
public class PlanOracleDao implements PlanDao {

	@Override
	public void insert(long memberId, String name, PlanInput in) throws SQLException {
		try (Connection conn = DBUtil.getConnection()) {
			conn.setAutoCommit(false);
			try {
				long id = Sql.insert(conn,
						"INSERT INTO plan (member_id, game_id, banner_id, name, target_basis, include_income,"
								+ " include_events, include_packages, miss_count, pull_count)"
								+ " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
						"plan_id", memberId, in.getGameId(), in.getBannerId(), name, in.getBasis(),
						in.isIncludeIncome(), in.isIncludeEvents(), in.isIncludePackages(), in.getMissCount(),
						in.getPullCount());
				for (Map.Entry<Long, Long> e : in.getAmounts().entrySet()) {
					Sql.update(conn, "INSERT INTO plan_currency (plan_id, currency_id, amount) VALUES (?, ?, ?)", id,
							e.getKey(), e.getValue());
				}
				for (Long target : in.getTargets()) {
					Sql.update(conn, "INSERT INTO plan_target (plan_id, character_id) VALUES (?, ?)", id, target);
				}
				for (Long event : in.getExcludedEvents()) {
					Sql.update(conn, "INSERT INTO plan_event (plan_id, event_id) VALUES (?, ?)", id, event);
				}
				for (Map.Entry<Long, Integer> e : in.getPackageQuantities().entrySet()) {
					Sql.update(conn, "INSERT INTO plan_package (plan_id, package_id, quantity) VALUES (?, ?, ?)", id,
							e.getKey(), e.getValue());
				}
				for (Map.Entry<Long, Integer> e : in.getProductQuantities().entrySet()) {
					Sql.update(conn, "INSERT INTO plan_product (plan_id, product_id, quantity) VALUES (?, ?, ?)", id,
							e.getKey(), e.getValue());
				}
				conn.commit();
			} catch (SQLException e) {
				conn.rollback();
				throw e;
			}
		}
	}

	@Override
	public List<PlanRow> findByMember(long memberId) {
		return Sql.query("SELECT p.plan_id, p.name, g.name, b.name, p.created_at FROM plan p"
				+ " JOIN game g ON g.game_id = p.game_id JOIN banner b ON b.banner_id = p.banner_id"
				+ " WHERE p.member_id = ? ORDER BY p.created_at DESC, p.plan_id DESC",
				rs -> new PlanRow(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4),
						rs.getTimestamp(5).toLocalDateTime()),
				memberId);
	}

	@Override
	public PlanInput find(long memberId, long planId) {
		List<PlanInput> rows = Sql.query(
				"SELECT game_id, banner_id, target_basis, include_income, include_events, include_packages,"
						+ " miss_count, pull_count FROM plan WHERE plan_id = ? AND member_id = ?",
				rs -> {
					PlanInput in = new PlanInput(rs.getLong("game_id"), rs.getLong("banner_id"));
					in.setBasis(rs.getString("target_basis"));
					in.setIncludeIncome("Y".equals(rs.getString("include_income")));
					in.setIncludeEvents("Y".equals(rs.getString("include_events")));
					in.setIncludePackages("Y".equals(rs.getString("include_packages")));
					in.setMissCount(rs.getInt("miss_count"));
					in.setPullCount(rs.getInt("pull_count"));
					return in;
				}, planId, memberId);
		if (rows.isEmpty()) {
			return null;
		}
		PlanInput in = rows.get(0);
		Sql.query("SELECT currency_id, amount FROM plan_currency WHERE plan_id = ?",
				rs -> in.getAmounts().put(rs.getLong(1), rs.getLong(2)), planId);
		Sql.query("SELECT character_id FROM plan_target WHERE plan_id = ?", rs -> in.getTargets().add(rs.getLong(1)),
				planId);
		Sql.query("SELECT event_id FROM plan_event WHERE plan_id = ?",
				rs -> in.getExcludedEvents().add(rs.getLong(1)), planId);
		Sql.query("SELECT package_id, quantity FROM plan_package WHERE plan_id = ?",
				rs -> in.getPackageQuantities().put(rs.getLong(1), rs.getInt(2)), planId);
		Sql.query("SELECT product_id, quantity FROM plan_product WHERE plan_id = ?",
				rs -> in.getProductQuantities().put(rs.getLong(1), rs.getInt(2)), planId);
		return in;
	}
}
