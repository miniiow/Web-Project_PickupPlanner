package pickup.game;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import pickup.banner.BannerType;
import pickup.common.db.DBUtil;
import pickup.common.db.DataAccessException;

/** {@link GameDao} 의 Oracle 구현 */
public class GameOracleDao implements GameDao {

	@Override
	public List<Game> findActiveGames() {
		String sql = "SELECT game_id, code, name FROM game WHERE active = 'Y' ORDER BY game_id";
		List<Game> list = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql);
				ResultSet rs = ps.executeQuery()) {
			while (rs.next()) {
				list.add(new Game(rs.getLong("game_id"), rs.getString("code"), rs.getString("name")));
			}
		} catch (SQLException e) {
			throw new DataAccessException("게임 목록 조회 실패", e);
		}
		return list;
	}

	@Override
	public List<Server> findServers(long gameId) {
		String sql = "SELECT server_id, code, name, is_base FROM server "
				+ "WHERE game_id = ? ORDER BY is_base DESC, server_id";
		List<Server> list = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, gameId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					list.add(new Server(rs.getLong("server_id"), rs.getString("code"), rs.getString("name"),
							"Y".equals(rs.getString("is_base"))));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("서버 목록 조회 실패", e);
		}
		return list;
	}

	@Override
	public List<BannerType> findBannerTypes(long gameId) {
		String sql = "SELECT banner_type_id, code, name FROM banner_type WHERE game_id = ? ORDER BY banner_type_id";
		List<BannerType> list = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, gameId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					list.add(new BannerType(rs.getLong("banner_type_id"), rs.getString("code"), rs.getString("name")));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("배너 종류 조회 실패", e);
		}
		return list;
	}
}
