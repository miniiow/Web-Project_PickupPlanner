package pickup.importer;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import pickup.common.db.DBUtil;
import pickup.common.db.DataAccessException;
import pickup.common.db.Sql;

/** {@link ImportDao} 의 Oracle 구현 */
public class ImportOracleDao implements ImportDao {

	// ------------------------------------------------------------
	// 기준 데이터
	// ------------------------------------------------------------

	@Override
	public Map<String, TypeInfo> findTypes(long gameId) {
		Map<String, TypeInfo> map = new HashMap<>();
		String sql = "SELECT banner_type_id, code, default_rule_id, lead_days FROM banner_type WHERE game_id = ?";
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, gameId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					long rule = rs.getLong("default_rule_id");
					Long ruleId = rs.wasNull() ? null : rule;
					int lead = rs.getInt("lead_days");
					Integer leadDays = rs.wasNull() ? null : lead;
					map.put(rs.getString("code"),
							new TypeInfo(rs.getLong("banner_type_id"), rs.getString("code"), ruleId, leadDays));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("배너 종류 조회 실패", e);
		}
		return map;
	}

	@Override
	public Map<Integer, Long> findRarities(long gameId) {
		Map<Integer, Long> map = new HashMap<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement("SELECT rank_no, rarity_id FROM rarity WHERE game_id = ?")) {
			ps.setLong(1, gameId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					map.put(rs.getInt(1), rs.getLong(2));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("등급 조회 실패", e);
		}
		return map;
	}

	@Override
	public Map<String, CharacterRow> findCharacters(long gameId) {
		Map<String, CharacterRow> map = new HashMap<>();
		String sql = "SELECT character_id, external_id, name, base_released FROM game_character"
				+ " WHERE game_id = ? AND external_id IS NOT NULL";
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, gameId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					map.put(rs.getString("external_id"), new CharacterRow(rs.getLong("character_id"),
							rs.getString("name"), "Y".equals(rs.getString("base_released"))));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("캐릭터 조회 실패", e);
		}
		return map;
	}

	@Override
	public Map<String, ScheduleRow> findSchedules(long gameId) {
		Map<String, ScheduleRow> map = new HashMap<>();
		String sql = "SELECT s.server_id, s.external_id, s.start_at, s.end_at, s.confirmed, b.banner_id, b.name,"
				+ " (SELECT COUNT(*) FROM banner_pickup p WHERE p.banner_id = b.banner_id) AS pickups,"
				+ " (SELECT COUNT(*) FROM banner_avail a WHERE a.banner_id = b.banner_id) AS avails"
				+ " FROM banner_schedule s JOIN banner b ON b.banner_id = s.banner_id"
				+ " WHERE b.game_id = ? AND s.external_id IS NOT NULL";
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, gameId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					map.put(rs.getLong("server_id") + ":" + rs.getString("external_id"),
							new ScheduleRow(rs.getLong("banner_id"), rs.getString("name"),
									rs.getTimestamp("start_at").toLocalDateTime(),
									rs.getTimestamp("end_at").toLocalDateTime(),
									"Y".equals(rs.getString("confirmed")), rs.getInt("pickups"), rs.getInt("avails")));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("배너 일정 조회 실패", e);
		}
		return map;
	}

	// ------------------------------------------------------------
	// 실행 기록과 확인 대기 항목
	// ------------------------------------------------------------

	@Override
	public long insertBatch(long gameId, String source, Long memberId, String result, String message) {
		String sql = "INSERT INTO import_batch (game_id, source, executed_by, result, message) VALUES (?, ?, ?, ?, ?)";
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql, new String[] { "batch_id" })) {
			ps.setLong(1, gameId);
			ps.setString(2, source);
			setLong(ps, 3, memberId);
			ps.setString(4, result);
			ps.setString(5, cut(message, 1000));
			ps.executeUpdate();
			try (ResultSet keys = ps.getGeneratedKeys()) {
				keys.next();
				return keys.getLong(1);
			}
		} catch (SQLException e) {
			throw new DataAccessException("가져오기 기록 저장 실패", e);
		}
	}

	@Override
	public void updateBatch(long batchId, String result, String message) {
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(
						"UPDATE import_batch SET result = ?, message = ? WHERE batch_id = ?")) {
			ps.setString(1, result);
			ps.setString(2, cut(message, 1000));
			ps.setLong(3, batchId);
			ps.executeUpdate();
		} catch (SQLException e) {
			throw new DataAccessException("가져오기 기록 저장 실패", e);
		}
	}

	@Override
	public Map<String, EventScheduleRow> findEventSchedules(long gameId) {
		Map<String, EventScheduleRow> map = new HashMap<>();
		Sql.query("SELECT s.server_id, e.external_id, e.name, s.start_at, s.end_at, s.confirmed FROM game_event e"
				+ " JOIN event_schedule s ON s.event_id = e.event_id"
				+ " WHERE e.game_id = ? AND e.external_id IS NOT NULL",
				rs -> map.put(rs.getLong("server_id") + ":" + rs.getString("external_id"),
						new EventScheduleRow(rs.getString("name"), rs.getTimestamp("start_at").toLocalDateTime(),
								rs.getTimestamp("end_at").toLocalDateTime(), "Y".equals(rs.getString("confirmed")))),
				gameId);
		return map;
	}

	@Override
	public void insertItems(long gameId, long batchId, List<NewItem> items) {
		String delete = "DELETE FROM import_item i WHERE i.status = 'WAITING' AND i.entity_type = ?"
				+ " AND i.external_id = ? AND NVL(i.server_id, -1) = NVL(?, -1)"
				+ " AND i.batch_id IN (SELECT batch_id FROM import_batch WHERE game_id = ?)";
		String insert = "INSERT INTO import_item (batch_id, entity_type, server_id, external_id, change_type, payload)"
				+ " VALUES (?, ?, ?, ?, ?, ?)";
		try (Connection conn = DBUtil.getConnection()) {
			conn.setAutoCommit(false);
			try (PreparedStatement del = conn.prepareStatement(delete);
					PreparedStatement ins = conn.prepareStatement(insert)) {
				for (NewItem item : items) {
					del.setString(1, item.entityType());
					del.setString(2, item.externalId());
					setLong(del, 3, item.serverId());
					del.setLong(4, gameId);
					del.addBatch();
					ins.setLong(1, batchId);
					ins.setString(2, item.entityType());
					setLong(ins, 3, item.serverId());
					ins.setString(4, item.externalId());
					ins.setString(5, item.changeType());
					ins.setString(6, item.payload());
					ins.addBatch();
				}
				del.executeBatch();
				ins.executeBatch();
				conn.commit();
			} catch (SQLException | RuntimeException e) {
				conn.rollback();
				throw e;
			}
		} catch (SQLException e) {
			throw new DataAccessException("확인 대기 항목 저장 실패", e);
		}
	}

	@Override
	public List<ItemRow> findWaitingItems(long gameId) {
		return findItems("WHERE b.game_id = ? AND i.status = 'WAITING' ORDER BY i.entity_type DESC, i.item_id", gameId);
	}

	@Override
	public ItemRow findItem(long itemId) {
		List<ItemRow> list = findItems("WHERE i.item_id = ?", itemId);
		return list.isEmpty() ? null : list.get(0);
	}

	private List<ItemRow> findItems(String where, long param) {
		String sql = "SELECT i.item_id, i.batch_id, i.entity_type, i.server_id, i.external_id, i.change_type,"
				+ " i.payload, i.status, b.executed_at"
				+ " FROM import_item i JOIN import_batch b ON b.batch_id = i.batch_id " + where;
		List<ItemRow> list = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, param);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					long server = rs.getLong("server_id");
					Long serverId = rs.wasNull() ? null : server;
					list.add(new ItemRow(rs.getLong("item_id"), rs.getLong("batch_id"), rs.getString("entity_type"),
							serverId, rs.getString("external_id"), rs.getString("change_type"),
							rs.getString("payload"), rs.getString("status"),
							rs.getTimestamp("executed_at").toLocalDateTime()));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("가져온 항목 조회 실패", e);
		}
		return list;
	}

	@Override
	public List<BatchRow> findRecentBatches(long gameId, int limit) {
		String sql = "SELECT b.batch_id, b.source, b.executed_at, b.result, b.message, m.login_id"
				+ " FROM import_batch b LEFT JOIN member m ON m.member_id = b.executed_by"
				+ " WHERE b.game_id = ? ORDER BY b.batch_id DESC FETCH FIRST ? ROWS ONLY";
		List<BatchRow> list = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, gameId);
			ps.setInt(2, limit);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					list.add(new BatchRow(rs.getLong("batch_id"), rs.getString("source"),
							rs.getTimestamp("executed_at").toLocalDateTime(), rs.getString("result"),
							rs.getString("message"), rs.getString("login_id")));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("가져오기 기록 조회 실패", e);
		}
		return list;
	}

	@Override
	public void markItem(Connection conn, long itemId, String status, Long memberId) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement(
				"UPDATE import_item SET status = ?, reviewed_by = ?, reviewed_at = SYSTIMESTAMP"
						+ " WHERE item_id = ? AND status = 'WAITING'")) {
			ps.setString(1, status);
			setLong(ps, 2, memberId);
			ps.setLong(3, itemId);
			ps.executeUpdate();
		}
	}

	// ------------------------------------------------------------
	// 반영 (F-53) : 호출하는 쪽이 트랜잭션을 연다
	// ------------------------------------------------------------

	@Override
	public Long findCharacterId(Connection conn, long gameId, String externalId) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement(
				"SELECT character_id FROM game_character WHERE game_id = ? AND external_id = ?")) {
			ps.setLong(1, gameId);
			ps.setString(2, externalId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getLong(1) : null;
			}
		}
	}

	@Override
	public void insertCharacter(Connection conn, long gameId, String externalId, String name, long rarityId,
			boolean released) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement(
				"INSERT INTO game_character (game_id, external_id, name, rarity_id, base_released) VALUES (?, ?, ?, ?, ?)")) {
			ps.setLong(1, gameId);
			ps.setString(2, externalId);
			ps.setString(3, cut(name, 100));
			ps.setLong(4, rarityId);
			ps.setString(5, released ? "Y" : "N");
			ps.executeUpdate();
		}
	}

	@Override
	public int updateCharacter(Connection conn, long gameId, String externalId, String name, boolean released)
			throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement(
				"UPDATE game_character SET name = ?, base_released = ? WHERE game_id = ? AND external_id = ?")) {
			ps.setString(1, cut(name, 100));
			ps.setString(2, released ? "Y" : "N");
			ps.setLong(3, gameId);
			ps.setString(4, externalId);
			return ps.executeUpdate();
		}
	}

	@Override
	public Long findBannerBySchedule(Connection conn, long serverId, String externalId) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement(
				"SELECT banner_id FROM banner_schedule WHERE server_id = ? AND external_id = ?")) {
			ps.setLong(1, serverId);
			ps.setString(2, externalId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getLong(1) : null;
			}
		}
	}

	@Override
	public String[] findSchedule(Connection conn, long bannerId, long serverId) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement(
				"SELECT external_id, confirmed FROM banner_schedule WHERE banner_id = ? AND server_id = ?")) {
			ps.setLong(1, bannerId);
			ps.setLong(2, serverId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? new String[] { rs.getString(1), rs.getString(2) } : null;
			}
		}
	}

	@Override
	public long insertBanner(Connection conn, long gameId, long typeId, long ruleId, String name, String status)
			throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement(
				"INSERT INTO banner (game_id, banner_type_id, rule_id, name, status) VALUES (?, ?, ?, ?, ?)",
				new String[] { "banner_id" })) {
			ps.setLong(1, gameId);
			ps.setLong(2, typeId);
			ps.setLong(3, ruleId);
			ps.setString(4, cut(name, 200));
			ps.setString(5, status);
			ps.executeUpdate();
			try (ResultSet keys = ps.getGeneratedKeys()) {
				keys.next();
				return keys.getLong(1);
			}
		}
	}

	@Override
	public void updateBannerName(Connection conn, long bannerId, String name) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement("UPDATE banner SET name = ? WHERE banner_id = ?")) {
			ps.setString(1, cut(name, 200));
			ps.setLong(2, bannerId);
			ps.executeUpdate();
		}
	}

	@Override
	public void upsertSchedule(Connection conn, long bannerId, long serverId, String externalId,
			LocalDateTime start, LocalDateTime end, boolean confirmed) throws SQLException {
		String sql = "MERGE INTO banner_schedule s"
				+ " USING (SELECT ? AS banner_id, ? AS server_id FROM dual) x"
				+ " ON (s.banner_id = x.banner_id AND s.server_id = x.server_id)"
				+ " WHEN MATCHED THEN UPDATE SET s.external_id = ?, s.start_at = ?, s.end_at = ?, s.confirmed = ?"
				+ " WHEN NOT MATCHED THEN INSERT (banner_id, server_id, external_id, start_at, end_at, confirmed)"
				+ " VALUES (x.banner_id, x.server_id, ?, ?, ?, ?)";
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, bannerId);
			ps.setLong(2, serverId);
			for (int base : new int[] { 3, 7 }) {
				ps.setString(base, externalId);
				ps.setTimestamp(base + 1, Timestamp.valueOf(start));
				ps.setTimestamp(base + 2, Timestamp.valueOf(end));
				ps.setString(base + 3, confirmed ? "Y" : "N");
			}
			ps.executeUpdate();
		}
	}

	@Override
	public int countPickups(Connection conn, long bannerId) throws SQLException {
		return count(conn, "SELECT COUNT(*) FROM banner_pickup WHERE banner_id = ?", bannerId);
	}

	@Override
	public int countAvail(Connection conn, long bannerId) throws SQLException {
		return count(conn, "SELECT COUNT(*) FROM banner_avail WHERE banner_id = ?", bannerId);
	}

	@Override
	public void insertPickups(Connection conn, long bannerId, List<long[]> characterIdAndOrder,
			List<BigDecimal> weights) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement(
				"INSERT INTO banner_pickup (banner_id, character_id, weight, sort_order) VALUES (?, ?, ?, ?)")) {
			for (int i = 0; i < characterIdAndOrder.size(); i++) {
				ps.setLong(1, bannerId);
				ps.setLong(2, characterIdAndOrder.get(i)[0]);
				ps.setBigDecimal(3, weights.get(i));
				ps.setLong(4, characterIdAndOrder.get(i)[1]);
				ps.addBatch();
			}
			ps.executeBatch();
		}
	}

	@Override
	public void insertAvail(Connection conn, long bannerId, List<Long> characterIds) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement(
				"INSERT INTO banner_avail (banner_id, character_id) VALUES (?, ?)")) {
			for (long id : characterIds) {
				ps.setLong(1, bannerId);
				ps.setLong(2, id);
				ps.addBatch();
			}
			ps.executeBatch();
		}
	}

	@Override
	public void updateAvailWeight(Connection conn, long bannerId, long characterId, BigDecimal weight)
			throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement(
				"UPDATE banner_avail SET weight = ? WHERE banner_id = ? AND character_id = ?")) {
			ps.setBigDecimal(1, weight);
			ps.setLong(2, bannerId);
			ps.setLong(3, characterId);
			ps.executeUpdate();
		}
	}

	@Override
	public Long findEventId(Connection conn, long gameId, String externalId) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement(
				"SELECT event_id FROM game_event WHERE game_id = ? AND external_id = ?")) {
			Sql.bind(ps, gameId, externalId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? rs.getLong(1) : null;
			}
		}
	}

	@Override
	public long insertEvent(Connection conn, long gameId, String externalId, String name) throws SQLException {
		return Sql.insert(conn, "INSERT INTO game_event (game_id, external_id, name, status) VALUES (?, ?, ?, 'PENDING')",
				"event_id", gameId, externalId, cut(name, 200));
	}

	@Override
	public void updateEventName(Connection conn, long eventId, String name) throws SQLException {
		Sql.update(conn, "UPDATE game_event SET name = ? WHERE event_id = ?", cut(name, 200), eventId);
	}

	@Override
	public Boolean findEventConfirmed(Connection conn, long eventId, long serverId) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement(
				"SELECT confirmed FROM event_schedule WHERE event_id = ? AND server_id = ?")) {
			Sql.bind(ps, eventId, serverId);
			try (ResultSet rs = ps.executeQuery()) {
				return rs.next() ? "Y".equals(rs.getString(1)) : null;
			}
		}
	}

	@Override
	public void upsertEventSchedule(Connection conn, long eventId, long serverId, LocalDateTime start,
			LocalDateTime end, boolean confirmed) throws SQLException {
		Timestamp from = Timestamp.valueOf(start);
		Timestamp to = Timestamp.valueOf(end);
		String flag = confirmed ? "Y" : "N";
		Sql.update(conn, "MERGE INTO event_schedule s"
				+ " USING (SELECT ? AS event_id, ? AS server_id FROM dual) x"
				+ " ON (s.event_id = x.event_id AND s.server_id = x.server_id)"
				+ " WHEN MATCHED THEN UPDATE SET s.start_at = ?, s.end_at = ?, s.confirmed = ?"
				+ " WHEN NOT MATCHED THEN INSERT (event_id, server_id, start_at, end_at, confirmed)"
				+ " VALUES (x.event_id, x.server_id, ?, ?, ?)",
				eventId, serverId, from, to, flag, from, to, flag);
	}

	// ------------------------------------------------------------
	// 공통
	// ------------------------------------------------------------

	private static int count(Connection conn, String sql, long id) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, id);
			try (ResultSet rs = ps.executeQuery()) {
				rs.next();
				return rs.getInt(1);
			}
		}
	}

	private static void setLong(PreparedStatement ps, int index, Long value) throws SQLException {
		if (value == null) {
			ps.setNull(index, Types.NUMERIC);
		} else {
			ps.setLong(index, value);
		}
	}

	private static String cut(String value, int max) {
		return value == null || value.length() <= max ? value : value.substring(0, max);
	}
}
