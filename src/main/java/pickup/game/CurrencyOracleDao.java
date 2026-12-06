package pickup.game;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import pickup.common.db.DBUtil;
import pickup.common.db.DataAccessException;

/** {@link CurrencyDao} 의 Oracle 구현 */
public class CurrencyOracleDao implements CurrencyDao {

	@Override
	public CurrencySetup findSetup(long gameId) {
		CurrencySetup setup = new CurrencySetup();
		try (Connection conn = DBUtil.getConnection()) {
			try (PreparedStatement ps = conn.prepareStatement(
					"SELECT currency_id, code, name, sort_order, image_path FROM currency"
							+ " WHERE game_id = ? AND active = 'Y' ORDER BY sort_order, currency_id")) {
				ps.setLong(1, gameId);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						setup.getCurrencies().add(new CurrencyVO(rs.getLong("currency_id"), rs.getString("code"),
								rs.getString("name"), rs.getInt("sort_order"), rs.getString("image_path")));
					}
				}
			}
			try (PreparedStatement ps = conn.prepareStatement(
					"SELECT from_currency_id, to_currency_id, from_amount, to_amount FROM currency_exchange"
							+ " WHERE game_id = ? ORDER BY exchange_id")) {
				ps.setLong(1, gameId);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						setup.getExchanges().add(new CurrencySetup.Exchange(rs.getLong("from_currency_id"),
								rs.getLong("to_currency_id"), rs.getLong("from_amount"), rs.getLong("to_amount")));
					}
				}
			}
			try (PreparedStatement ps = conn.prepareStatement(
					"SELECT pc.currency_id, pc.cost_per_pull FROM pull_cost pc"
							+ " JOIN currency c ON c.currency_id = pc.currency_id"
							+ " WHERE c.game_id = ? AND c.active = 'Y'"
							+ " ORDER BY pc.cost_per_pull, c.sort_order")) {
				ps.setLong(1, gameId);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						setup.getPullCosts().add(new CurrencySetup.PullCost(rs.getLong("currency_id"),
								rs.getLong("cost_per_pull")));
					}
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("재화 설정 조회 실패", e);
		}
		return setup;
	}
}
