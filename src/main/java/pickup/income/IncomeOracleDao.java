package pickup.income;

import java.sql.Date;
import java.sql.SQLException;
import java.util.List;

import pickup.common.db.Sql;

/** {@link IncomeDao} 의 Oracle 구현 */
public class IncomeOracleDao implements IncomeDao {

	@Override
	public List<IncomeVO> findByGame(long gameId) {
		return Sql.query("SELECT income_id, game_id, currency_id, name, amount, period_type, start_date, end_date, active"
				+ " FROM income WHERE game_id = ? ORDER BY currency_id, period_type, income_id", rs -> {
					Date end = rs.getDate("end_date");
					return new IncomeVO(rs.getLong("income_id"), rs.getLong("game_id"), rs.getLong("currency_id"),
							rs.getString("name"), rs.getLong("amount"), rs.getString("period_type"),
							rs.getDate("start_date").toLocalDate(), end == null ? null : end.toLocalDate(),
							"Y".equals(rs.getString("active")));
				}, gameId);
	}

	@Override
	public void save(IncomeVO v) throws SQLException {
		Date start = Date.valueOf(v.getStartDate());
		Date end = v.getEndDate() == null ? null : Date.valueOf(v.getEndDate());
		if (v.getId() == null) {
			Sql.update("INSERT INTO income (game_id, currency_id, name, amount, period_type, start_date, end_date, active)"
					+ " VALUES (?, ?, ?, ?, ?, ?, ?, ?)", v.getGameId(), v.getCurrencyId(), v.getName(), v.getAmount(),
					v.getPeriodType(), start, end, v.isActive());
		} else {
			Sql.update("UPDATE income SET currency_id = ?, name = ?, amount = ?, period_type = ?, start_date = ?,"
					+ " end_date = ?, active = ? WHERE income_id = ? AND game_id = ?", v.getCurrencyId(), v.getName(),
					v.getAmount(), v.getPeriodType(), start, end, v.isActive(), v.getId(), v.getGameId());
		}
	}

	@Override
	public void delete(long gameId, long incomeId) throws SQLException {
		Sql.update("DELETE FROM income WHERE income_id = ? AND game_id = ?", incomeId, gameId);
	}
}
