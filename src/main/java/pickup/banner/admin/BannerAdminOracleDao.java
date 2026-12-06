package pickup.banner.admin;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import pickup.banner.character.CharacterVO;
import pickup.common.db.DBUtil;
import pickup.common.db.DataAccessException;
import pickup.common.util.Option;

/** {@link BannerAdminDao} 의 Oracle 구현 */
public class BannerAdminOracleDao implements BannerAdminDao {

	// ------------------------------------------------------------
	// 배너 목록
	// ------------------------------------------------------------

	@Override
	public int countBanners(long gameId, String status, String keyword) {
		List<Object> params = new ArrayList<>();
		String sql = "SELECT COUNT(*) FROM banner b " + where(gameId, status, keyword, params);
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bind(ps, params);
			try (ResultSet rs = ps.executeQuery()) {
				rs.next();
				return rs.getInt(1);
			}
		} catch (SQLException e) {
			throw new DataAccessException("관리자 배너 수 조회 실패", e);
		}
	}

	@Override
	public List<AdminBannerVO> findBanners(long gameId, long baseServerId, String status, String keyword,
			int offset, int size) {
		List<Object> params = new ArrayList<>();
		params.add(baseServerId);
		String whereSql = where(gameId, status, keyword, params);
		String sql = "SELECT b.banner_id, b.name, b.status, bt.name AS type_name, s.start_at, s.end_at, s.confirmed,"
				+ " (SELECT COUNT(*) FROM banner_pickup p WHERE p.banner_id = b.banner_id) AS pickups,"
				+ " (SELECT COUNT(*) FROM banner_avail a WHERE a.banner_id = b.banner_id) AS avails"
				+ " FROM banner b"
				+ " JOIN banner_type bt ON bt.banner_type_id = b.banner_type_id"
				+ " LEFT JOIN banner_schedule s ON s.banner_id = b.banner_id AND s.server_id = ? "
				+ whereSql
				+ " ORDER BY s.start_at DESC NULLS LAST, b.banner_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
		params.add(offset);
		params.add(size);
		List<AdminBannerVO> list = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bind(ps, params);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					list.add(new AdminBannerVO(rs.getLong("banner_id"), rs.getString("name"),
							rs.getString("type_name"), rs.getString("status"),
							toLocal(rs.getTimestamp("start_at")), toLocal(rs.getTimestamp("end_at")),
							"Y".equals(rs.getString("confirmed")), rs.getInt("pickups"), rs.getInt("avails")));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("관리자 배너 목록 조회 실패", e);
		}
		return list;
	}

	private static String where(long gameId, String status, String keyword, List<Object> params) {
		StringBuilder sql = new StringBuilder("WHERE b.game_id = ?");
		params.add(gameId);
		if (status != null) {
			sql.append(" AND b.status = ?");
			params.add(status);
		}
		if (keyword != null) {
			sql.append(" AND LOWER(b.name) LIKE ? ESCAPE '\\'");
			params.add("%" + keyword.toLowerCase(Locale.ROOT)
					.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%");
		}
		return sql.toString();
	}

	// ------------------------------------------------------------
	// 배너 등록·수정 (F-43)
	// ------------------------------------------------------------

	@Override
	public boolean loadForm(long bannerId, BannerForm form) {
		String sql = "SELECT game_id, banner_type_id, rule_id, name, note, status FROM banner WHERE banner_id = ?";
		try (Connection conn = DBUtil.getConnection()) {
			try (PreparedStatement ps = conn.prepareStatement(sql)) {
				ps.setLong(1, bannerId);
				try (ResultSet rs = ps.executeQuery()) {
					if (!rs.next()) {
						return false;
					}
					form.setId(bannerId);
					form.setGameId(rs.getLong("game_id"));
					form.setTypeId(rs.getLong("banner_type_id"));
					form.setRuleId(rs.getLong("rule_id"));
					form.setName(rs.getString("name"));
					form.setNote(rs.getString("note"));
					form.setStatus(rs.getString("status"));
				}
			}
			try (PreparedStatement ps = conn.prepareStatement(
					"SELECT server_id, start_at, end_at, confirmed, external_id FROM banner_schedule WHERE banner_id = ?")) {
				ps.setLong(1, bannerId);
				try (ResultSet rs = ps.executeQuery()) {
					while (rs.next()) {
						for (ScheduleForm s : form.getSchedules()) {
							if (s.getServerId() == rs.getLong("server_id")) {
								s.setStartAt(toLocal(rs.getTimestamp("start_at")));
								s.setEndAt(toLocal(rs.getTimestamp("end_at")));
								s.setConfirmed("Y".equals(rs.getString("confirmed")));
								s.setExternalId(rs.getString("external_id"));
							}
						}
					}
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("배너 조회 실패", e);
		}
		return true;
	}

	@Override
	public Long findGameId(long bannerId) {
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement("SELECT game_id FROM banner WHERE banner_id = ?")) {
			ps.setLong(1, bannerId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getLong(1) : null;
			}
		} catch (SQLException e) {
			throw new DataAccessException("배너 조회 실패", e);
		}
	}

	@Override
	public long saveBanner(BannerForm form, List<LocalDateTime> starts, List<LocalDateTime> ends) throws SQLException {
		try (Connection conn = DBUtil.getConnection()) {
			conn.setAutoCommit(false);
			try {
				long bannerId;
				if (form.isNew()) {
					try (PreparedStatement ps = conn.prepareStatement(
							"INSERT INTO banner (game_id, banner_type_id, rule_id, name, note, status) VALUES (?, ?, ?, ?, ?, ?)",
							new String[] { "banner_id" })) {
						ps.setLong(1, form.getGameId());
						ps.setLong(2, form.getTypeId());
						ps.setLong(3, form.getRuleId());
						ps.setString(4, form.getName());
						ps.setString(5, emptyToNull(form.getNote()));
						ps.setString(6, form.getStatus());
						ps.executeUpdate();
						try (ResultSet keys = ps.getGeneratedKeys()) {
							keys.next();
							bannerId = keys.getLong(1);
						}
					}
				} else {
					bannerId = form.getId();
					try (PreparedStatement ps = conn.prepareStatement(
							"UPDATE banner SET banner_type_id = ?, rule_id = ?, name = ?, note = ?, status = ?"
									+ " WHERE banner_id = ? AND game_id = ?")) {
						ps.setLong(1, form.getTypeId());
						ps.setLong(2, form.getRuleId());
						ps.setString(3, form.getName());
						ps.setString(4, emptyToNull(form.getNote()));
						ps.setString(5, form.getStatus());
						ps.setLong(6, bannerId);
						ps.setLong(7, form.getGameId());
						ps.executeUpdate();
					}
					try (PreparedStatement ps = conn.prepareStatement("DELETE FROM banner_schedule WHERE banner_id = ?")) {
						ps.setLong(1, bannerId);
						ps.executeUpdate();
					}
				}
				try (PreparedStatement ps = conn.prepareStatement(
						"INSERT INTO banner_schedule (banner_id, server_id, external_id, start_at, end_at, confirmed)"
								+ " VALUES (?, ?, ?, ?, ?, ?)")) {
					for (int i = 0; i < form.getSchedules().size(); i++) {
						ScheduleForm s = form.getSchedules().get(i);
						if (!s.isFilled()) {
							continue;
						}
						ps.setLong(1, bannerId);
						ps.setLong(2, s.getServerId());
						ps.setString(3, emptyToNull(s.getExternalId()));
						ps.setTimestamp(4, Timestamp.valueOf(starts.get(i)));
						ps.setTimestamp(5, Timestamp.valueOf(ends.get(i)));
						ps.setString(6, s.isConfirmed() ? "Y" : "N");
						ps.addBatch();
					}
					ps.executeBatch();
				}
				conn.commit();
				return bannerId;
			} catch (SQLException | RuntimeException e) {
				conn.rollback();
				throw e;
			}
		}
	}

	@Override
	public List<Option> findRules(long gameId) {
		return options("SELECT rule_id, name FROM gacha_rule WHERE game_id = ? AND active = 'Y' ORDER BY rule_id",
				gameId);
	}

	@Override
	public List<Option> findBannersWithAvail(long gameId) {
		return options("SELECT b.banner_id, b.name || ' (' || COUNT(*) || '명)' AS name"
				+ " FROM banner b JOIN banner_avail a ON a.banner_id = b.banner_id"
				+ " WHERE b.game_id = ? GROUP BY b.banner_id, b.name ORDER BY b.banner_id DESC", gameId);
	}

	// ------------------------------------------------------------
	// 캐릭터
	// ------------------------------------------------------------

	@Override
	public List<Long> findCharacterIdsByName(long gameId, String name) {
		List<Long> ids = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(
						"SELECT character_id FROM game_character WHERE game_id = ? AND name = ? AND active = 'Y'")) {
			ps.setLong(1, gameId);
			ps.setString(2, name);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					ids.add(rs.getLong(1));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("캐릭터 조회 실패", e);
		}
		return ids;
	}

	@Override
	public List<String> findCharacterNames(long gameId) {
		List<String> names = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(
						"SELECT DISTINCT name FROM game_character WHERE game_id = ? AND active = 'Y' ORDER BY name")) {
			ps.setLong(1, gameId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					names.add(rs.getString(1));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("캐릭터 이름 조회 실패", e);
		}
		return names;
	}

	// ------------------------------------------------------------
	// 픽업 (F-44)
	// ------------------------------------------------------------

	@Override
	public List<CharacterVO> findPickups(long bannerId) {
		String sql = "SELECT c.character_id, c.name, c.base_released, r.rarity_id, r.name AS rarity_name, r.rank_no,"
				+ " p.weight, p.sort_order"
				+ " FROM banner_pickup p"
				+ " JOIN game_character c ON c.character_id = p.character_id"
				+ " JOIN rarity r ON r.rarity_id = c.rarity_id"
				+ " WHERE p.banner_id = ? ORDER BY r.rank_no DESC, p.sort_order, c.character_id";
		List<CharacterVO> list = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, bannerId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					CharacterVO c = new CharacterVO(rs.getLong("character_id"), rs.getString("name"),
							rs.getLong("rarity_id"), rs.getString("rarity_name"), rs.getInt("rank_no"),
							"Y".equals(rs.getString("base_released")));
					c.setPickup(true);
					c.setWeight(rs.getBigDecimal("weight"));
					c.setSortOrder(rs.getInt("sort_order"));
					list.add(c);
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("픽업 조회 실패", e);
		}
		return list;
	}

	@Override
	public void addPickup(long bannerId, long characterId, BigDecimal weight, int sortOrder) throws SQLException {
		update("INSERT INTO banner_pickup (banner_id, character_id, weight, sort_order) VALUES (?, ?, ?, ?)",
				bannerId, characterId, weight, sortOrder);
	}

	@Override
	public int updatePickup(long bannerId, long characterId, BigDecimal weight, int sortOrder) throws SQLException {
		return update("UPDATE banner_pickup SET weight = ?, sort_order = ? WHERE banner_id = ? AND character_id = ?",
				weight, sortOrder, bannerId, characterId);
	}

	@Override
	public int removePickup(long bannerId, long characterId) throws SQLException {
		return update("DELETE FROM banner_pickup WHERE banner_id = ? AND character_id = ?", bannerId, characterId);
	}

	// ------------------------------------------------------------
	// 출현 목록 (F-61)
	// ------------------------------------------------------------

	@Override
	public int addAvail(long bannerId, long characterId) throws SQLException {
		return update("MERGE INTO banner_avail a USING (SELECT ? AS banner_id, ? AS character_id FROM dual) s"
				+ " ON (a.banner_id = s.banner_id AND a.character_id = s.character_id)"
				+ " WHEN NOT MATCHED THEN INSERT (banner_id, character_id) VALUES (s.banner_id, s.character_id)",
				bannerId, characterId);
	}

	@Override
	public int removeAvail(long bannerId, long characterId) throws SQLException {
		return update("DELETE FROM banner_avail WHERE banner_id = ? AND character_id = ?", bannerId, characterId);
	}

	@Override
	public int clearAvail(long bannerId) throws SQLException {
		return update("DELETE FROM banner_avail WHERE banner_id = ?", bannerId);
	}

	@Override
	public int copyAvail(long fromBannerId, long toBannerId) throws SQLException {
		return update("INSERT INTO banner_avail (banner_id, character_id, weight)"
				+ " SELECT ?, a.character_id, a.weight FROM banner_avail a"
				+ " WHERE a.banner_id = ?"
				+ " AND NOT EXISTS (SELECT 1 FROM banner_avail x WHERE x.banner_id = ? AND x.character_id = a.character_id)",
				toBannerId, fromBannerId, toBannerId);
	}

	@Override
	public int addPickupsToAvail(long bannerId) throws SQLException {
		return update("INSERT INTO banner_avail (banner_id, character_id)"
				+ " SELECT p.banner_id, p.character_id FROM banner_pickup p"
				+ " WHERE p.banner_id = ?"
				+ " AND EXISTS (SELECT 1 FROM banner_avail a WHERE a.banner_id = p.banner_id)"
				+ " AND NOT EXISTS (SELECT 1 FROM banner_avail x WHERE x.banner_id = p.banner_id AND x.character_id = p.character_id)",
				bannerId);
	}

	@Override
	public boolean isPickup(long bannerId, long characterId) {
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(
						"SELECT COUNT(*) FROM banner_pickup WHERE banner_id = ? AND character_id = ?")) {
			ps.setLong(1, bannerId);
			ps.setLong(2, characterId);
			try (ResultSet rs = ps.executeQuery()) {
				rs.next();
				return rs.getInt(1) > 0;
			}
		} catch (SQLException e) {
			throw new DataAccessException("픽업 확인 실패", e);
		}
	}

	// ------------------------------------------------------------
	// 공통
	// ------------------------------------------------------------

	private static int update(String sql, Object... params) throws SQLException {
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bind(ps, List.of(params));
			return ps.executeUpdate();
		}
	}

	private static List<Option> options(String sql, long gameId) {
		List<Option> list = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, gameId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					list.add(new Option(rs.getLong(1), rs.getString(2)));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("목록 조회 실패", e);
		}
		return list;
	}

	private static void bind(PreparedStatement ps, List<?> params) throws SQLException {
		for (int i = 0; i < params.size(); i++) {
			ps.setObject(i + 1, params.get(i));
		}
	}

	private static String emptyToNull(String value) {
		return value == null || value.isEmpty() ? null : value;
	}

	private static LocalDateTime toLocal(Timestamp ts) {
		return ts == null ? null : ts.toLocalDateTime();
	}
}
