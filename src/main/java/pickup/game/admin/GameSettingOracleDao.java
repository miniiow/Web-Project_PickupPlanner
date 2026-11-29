package pickup.game.admin;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import pickup.common.db.DBUtil;
import pickup.common.db.Sql;
import pickup.game.admin.SettingRows.CostRow;
import pickup.game.admin.SettingRows.CurrencyRow;
import pickup.game.admin.SettingRows.ExchangeRow;
import pickup.game.admin.SettingRows.GameRow;
import pickup.game.admin.SettingRows.PityGroupRow;
import pickup.game.admin.SettingRows.RarityRow;
import pickup.game.admin.SettingRows.ServerRow;
import pickup.game.admin.SettingRows.TypeRow;

/** {@link GameSettingDao} 의 Oracle 구현 */
public class GameSettingOracleDao implements GameSettingDao {

	// ------------------------------------------------------------
	// 조회
	// ------------------------------------------------------------

	@Override
	public List<GameRow> findGames() {
		return Sql.query("SELECT game_id, code, name, active FROM game ORDER BY game_id",
				rs -> new GameRow(rs.getLong(1), rs.getString(2), rs.getString(3), "Y".equals(rs.getString(4))));
	}

	@Override
	public GameRow findGame(long gameId) {
		List<GameRow> list = Sql.query("SELECT game_id, code, name, active FROM game WHERE game_id = ?",
				rs -> new GameRow(rs.getLong(1), rs.getString(2), rs.getString(3), "Y".equals(rs.getString(4))), gameId);
		return list.isEmpty() ? null : list.get(0);
	}

	@Override
	public List<ServerRow> findServers(long gameId) {
		return Sql.query("SELECT server_id, code, name, is_base FROM server WHERE game_id = ? ORDER BY is_base DESC, server_id",
				rs -> new ServerRow(rs.getLong(1), rs.getString(2), rs.getString(3), "Y".equals(rs.getString(4))), gameId);
	}

	@Override
	public List<RarityRow> findRarities(long gameId) {
		return Sql.query("SELECT rarity_id, code, name, rank_no, is_top FROM rarity WHERE game_id = ? ORDER BY rank_no DESC",
				rs -> new RarityRow(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getInt(4),
						"Y".equals(rs.getString(5))), gameId);
	}

	@Override
	public List<CurrencyRow> findCurrencies(long gameId) {
		return Sql.query("SELECT currency_id, code, name, external_id, sort_order, active FROM currency"
				+ " WHERE game_id = ? ORDER BY sort_order, currency_id",
				rs -> new CurrencyRow(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5),
						"Y".equals(rs.getString(6))), gameId);
	}

	@Override
	public List<ExchangeRow> findExchanges(long gameId) {
		return Sql.query("SELECT exchange_id, from_currency_id, to_currency_id, from_amount, to_amount"
				+ " FROM currency_exchange WHERE game_id = ? ORDER BY exchange_id",
				rs -> new ExchangeRow(rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4), rs.getLong(5)), gameId);
	}

	@Override
	public List<CostRow> findCosts(long gameId) {
		return Sql.query("SELECT pc.pull_cost_id, pc.currency_id, pc.cost_per_pull FROM pull_cost pc"
				+ " JOIN currency c ON c.currency_id = pc.currency_id WHERE c.game_id = ? ORDER BY pc.cost_per_pull",
				rs -> new CostRow(rs.getLong(1), rs.getLong(2), rs.getLong(3)), gameId);
	}

	@Override
	public List<TypeRow> findTypes(long gameId) {
		return Sql.query("SELECT banner_type_id, code, name, default_rule_id, pool_code, lead_days FROM banner_type"
				+ " WHERE game_id = ? ORDER BY banner_type_id",
				rs -> new TypeRow(rs.getLong(1), rs.getString(2), rs.getString(3), Sql.nullableLong(rs, "default_rule_id"),
						rs.getString(5), Sql.nullableInt(rs, "lead_days")), gameId);
	}

	@Override
	public List<PityGroupRow> findPityGroups(long gameId) {
		return Sql.query("SELECT pity_group_id, code, name FROM pity_group WHERE game_id = ? ORDER BY pity_group_id",
				rs -> new PityGroupRow(rs.getLong(1), rs.getString(2), rs.getString(3)), gameId);
	}

	@Override
	public List<String> findPoolCodes(long gameId) {
		return Sql.query("SELECT DISTINCT cp.pool_code FROM character_pool cp"
				+ " JOIN game_character c ON c.character_id = cp.character_id WHERE c.game_id = ? ORDER BY 1",
				rs -> rs.getString(1), gameId);
	}

	// ------------------------------------------------------------
	// 저장
	// ------------------------------------------------------------

	@Override
	public long saveGame(Long id, String code, String name, boolean active) throws SQLException {
		if (id == null) {
			try (Connection conn = DBUtil.getConnection()) {
				return Sql.insert(conn, "INSERT INTO game (code, name, active) VALUES (?, ?, ?)", "game_id",
						code, name, active);
			}
		}
		Sql.update("UPDATE game SET code = ?, name = ?, active = ? WHERE game_id = ?", code, name, active, id);
		return id;
	}

	@Override
	public void saveServer(long gameId, Long id, String code, String name, boolean base) throws SQLException {
		try (Connection conn = DBUtil.getConnection()) {
			conn.setAutoCommit(false);
			try {
				if (base) {
					Sql.update(conn, "UPDATE server SET is_base = 'N' WHERE game_id = ?", gameId);
				}
				if (id == null) {
					Sql.update(conn, "INSERT INTO server (game_id, code, name, is_base) VALUES (?, ?, ?, ?)",
							gameId, code, name, base);
				} else {
					Sql.update(conn, "UPDATE server SET code = ?, name = ?, is_base = ? WHERE server_id = ? AND game_id = ?",
							code, name, base, id, gameId);
				}
				conn.commit();
			} catch (SQLException | RuntimeException e) {
				conn.rollback();
				throw e;
			}
		}
	}

	@Override
	public void saveRarity(long gameId, Long id, String code, String name, int rankNo, boolean top) throws SQLException {
		if (id == null) {
			Sql.update("INSERT INTO rarity (game_id, code, name, rank_no, is_top) VALUES (?, ?, ?, ?, ?)",
					gameId, code, name, rankNo, top);
		} else {
			Sql.update("UPDATE rarity SET code = ?, name = ?, rank_no = ?, is_top = ? WHERE rarity_id = ? AND game_id = ?",
					code, name, rankNo, top, id, gameId);
		}
	}

	@Override
	public void saveCurrency(long gameId, Long id, String code, String name, String externalId, int sortOrder,
			boolean active) throws SQLException {
		if (id == null) {
			Sql.update("INSERT INTO currency (game_id, code, name, external_id, sort_order, active) VALUES (?, ?, ?, ?, ?, ?)",
					gameId, code, name, externalId, sortOrder, active);
		} else {
			Sql.update("UPDATE currency SET code = ?, name = ?, external_id = ?, sort_order = ?, active = ?"
					+ " WHERE currency_id = ? AND game_id = ?", code, name, externalId, sortOrder, active, id, gameId);
		}
	}

	@Override
	public void saveExchange(long gameId, Long id, long fromId, long toId, long fromAmount, long toAmount)
			throws SQLException {
		if (id == null) {
			Sql.update("INSERT INTO currency_exchange (game_id, from_currency_id, to_currency_id, from_amount, to_amount)"
					+ " VALUES (?, ?, ?, ?, ?)", gameId, fromId, toId, fromAmount, toAmount);
		} else {
			Sql.update("UPDATE currency_exchange SET from_currency_id = ?, to_currency_id = ?, from_amount = ?, to_amount = ?"
					+ " WHERE exchange_id = ? AND game_id = ?", fromId, toId, fromAmount, toAmount, id, gameId);
		}
	}

	@Override
	public void saveCost(long gameId, Long id, long currencyId, long cost) throws SQLException {
		if (id == null) {
			Sql.update("INSERT INTO pull_cost (currency_id, cost_per_pull) VALUES (?, ?)", currencyId, cost);
		} else {
			Sql.update("UPDATE pull_cost SET currency_id = ?, cost_per_pull = ? WHERE pull_cost_id = ?"
					+ " AND currency_id IN (SELECT currency_id FROM currency WHERE game_id = ?)", currencyId, cost, id, gameId);
		}
	}

	@Override
	public void saveType(long gameId, Long id, String code, String name, Long defaultRuleId, String poolCode,
			Integer leadDays) throws SQLException {
		if (id == null) {
			Sql.update("INSERT INTO banner_type (game_id, code, name, default_rule_id, pool_code, lead_days)"
					+ " VALUES (?, ?, ?, ?, ?, ?)", gameId, code, name, defaultRuleId, poolCode, leadDays);
		} else {
			Sql.update("UPDATE banner_type SET code = ?, name = ?, default_rule_id = ?, pool_code = ?, lead_days = ?"
					+ " WHERE banner_type_id = ? AND game_id = ?", code, name, defaultRuleId, poolCode, leadDays, id, gameId);
		}
	}

	@Override
	public int delete(String table, String idColumn, long id, long gameId) throws SQLException {
		String scope = switch (table) {
			case "pull_cost" -> " AND currency_id IN (SELECT currency_id FROM currency WHERE game_id = ?)";
			default -> " AND game_id = ?";
		};
		return Sql.update("DELETE FROM " + table + " WHERE " + idColumn + " = ?" + scope, id, gameId);
	}
}
