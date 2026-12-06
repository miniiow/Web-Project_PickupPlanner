package pickup.wallet;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

import pickup.common.db.DBUtil;
import pickup.common.db.Sql;
import pickup.gacha.engine.Wallet;

/** {@link WalletDao} 의 Oracle 구현 */
public class WalletOracleDao implements WalletDao {

	@Override
	public Map<Long, Wallet> findByMember(long memberId, String usage) {
		Map<Long, Wallet> wallets = new HashMap<>();
		Sql.query("SELECT c.game_id, m.currency_id, m.amount FROM member_currency m"
				+ " JOIN currency c ON c.currency_id = m.currency_id"
				+ " WHERE m.member_id = ? AND m.usage_code = ? ORDER BY m.currency_id", rs -> {
					wallets.computeIfAbsent(rs.getLong(1), id -> new Wallet()).setBalance(rs.getLong(2), rs.getLong(3));
					return null;
				}, memberId, usage);
		return wallets;
	}

	@Override
	public void replace(long memberId, String usage, long gameId, Wallet wallet) throws SQLException {
		try (Connection conn = DBUtil.getConnection()) {
			conn.setAutoCommit(false);
			try {
				Sql.update(conn, "DELETE FROM member_currency WHERE member_id = ? AND usage_code = ?"
						+ " AND currency_id IN (SELECT currency_id FROM currency WHERE game_id = ?)", memberId, usage, gameId);
				for (Map.Entry<Long, Long> e : wallet.getBalances().entrySet()) {
					Sql.update(conn, "INSERT INTO member_currency (member_id, usage_code, currency_id, amount)"
							+ " VALUES (?, ?, ?, ?)", memberId, usage, e.getKey(), e.getValue());
				}
				conn.commit();
			} catch (SQLException e) {
				conn.rollback();
				throw e;
			}
		}
	}
}
