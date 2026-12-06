package pickup.shop;

import java.sql.SQLException;
import java.util.List;

import pickup.common.db.Sql;

/** {@link ProductDao} 의 Oracle 구현 */
public class ProductOracleDao implements ProductDao {

	private static final int CHILD_FOUND = 2292;

	@Override
	public List<ProductVO> findByGame(long gameId) {
		return Sql.query("SELECT product_id, game_id, currency_id, name, price, amount, active FROM currency_product"
				+ " WHERE game_id = ? ORDER BY price, product_id",
				rs -> new ProductVO(rs.getLong("product_id"), rs.getLong("game_id"), rs.getLong("currency_id"),
						rs.getString("name"), rs.getLong("price"), rs.getLong("amount"),
						"Y".equals(rs.getString("active"))),
				gameId);
	}

	@Override
	public void save(ProductVO v) throws SQLException {
		if (v.getId() == null) {
			Sql.update("INSERT INTO currency_product (game_id, currency_id, name, price, amount, active)"
					+ " VALUES (?, ?, ?, ?, ?, ?)", v.getGameId(), v.getCurrencyId(), v.getName(), v.getPrice(),
					v.getAmount(), v.isActive());
		} else {
			Sql.update("UPDATE currency_product SET currency_id = ?, name = ?, price = ?, amount = ?, active = ?"
					+ " WHERE product_id = ? AND game_id = ?", v.getCurrencyId(), v.getName(), v.getPrice(),
					v.getAmount(), v.isActive(), v.getId(), v.getGameId());
		}
	}

	@Override
	public boolean deleteOrDisable(long gameId, long productId) throws SQLException {
		try {
			Sql.update("DELETE FROM currency_product WHERE product_id = ? AND game_id = ?", productId, gameId);
			return true;
		} catch (SQLException e) {
			if (e.getErrorCode() != CHILD_FOUND) {
				throw e;
			}
			Sql.update("UPDATE currency_product SET active = 'N' WHERE product_id = ? AND game_id = ?", productId, gameId);
			return false;
		}
	}
}
