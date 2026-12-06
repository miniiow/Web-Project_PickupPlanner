package pickup.shop;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import pickup.common.db.DBUtil;
import pickup.common.db.Sql;
import pickup.event.ScheduleVO;

/** {@link PackageDao} 의 Oracle 구현 */
public class PackageOracleDao implements PackageDao {

	private static final int CHILD_FOUND = 2292;

	private record Row(long id, long gameId, Long eventId, String name, String kind, long price, Integer limit,
			String status) {
	}

	@Override
	public List<PackageVO> findByGame(long gameId) {
		return load("p.game_id = ?", gameId);
	}

	@Override
	public PackageVO find(long packageId) {
		List<PackageVO> packs = load("p.package_id = ?", packageId);
		return packs.isEmpty() ? null : packs.get(0);
	}

	private List<PackageVO> load(String where, long value) {
		List<Row> rows = Sql.query("SELECT p.package_id, p.game_id, p.event_id, p.name, p.kind, p.price,"
				+ " p.purchase_limit, p.status FROM package p WHERE " + where + " ORDER BY p.package_id DESC",
				rs -> new Row(rs.getLong("package_id"), rs.getLong("game_id"), Sql.nullableLong(rs, "event_id"),
						rs.getString("name"), rs.getString("kind"), rs.getLong("price"),
						Sql.nullableInt(rs, "purchase_limit"), rs.getString("status")),
				value);
		Map<Long, Map<Long, ScheduleVO>> schedules = new HashMap<>();
		Sql.query("SELECT s.package_id, s.server_id, s.start_at, s.end_at, s.confirmed FROM package_schedule s"
				+ " JOIN package p ON p.package_id = s.package_id WHERE " + where, rs -> {
					Timestamp end = rs.getTimestamp(4);
					ScheduleVO schedule = new ScheduleVO(rs.getLong(2), rs.getTimestamp(3).toLocalDateTime(),
							end == null ? null : end.toLocalDateTime(), "Y".equals(rs.getString(5)));
					return schedules.computeIfAbsent(rs.getLong(1), id -> new LinkedHashMap<>())
							.put(schedule.getServerId(), schedule);
				}, value);
		Map<Long, Map<Long, Long>> items = new HashMap<>();
		Sql.query("SELECT i.package_id, i.currency_id, i.amount FROM package_item i"
				+ " JOIN package p ON p.package_id = i.package_id WHERE " + where,
				rs -> items.computeIfAbsent(rs.getLong(1), id -> new LinkedHashMap<>()).put(rs.getLong(2),
						rs.getLong(3)),
				value);

		List<PackageVO> packs = new ArrayList<>();
		for (Row r : rows) {
			packs.add(new PackageVO(r.id(), r.gameId(), r.eventId(), r.name(), r.kind(), r.price(), r.limit(),
					r.status(), schedules.getOrDefault(r.id(), Map.of()), items.getOrDefault(r.id(), Map.of())));
		}
		return packs;
	}

	@Override
	public long save(PackageVO pack) throws SQLException {
		try (Connection conn = DBUtil.getConnection()) {
			conn.setAutoCommit(false);
			try {
				long id;
				if (pack.getId() == null) {
					id = Sql.insert(conn, "INSERT INTO package (game_id, event_id, name, kind, price, purchase_limit, status)"
							+ " VALUES (?, ?, ?, ?, ?, ?, ?)", "package_id", pack.getGameId(), pack.getEventId(),
							pack.getName(), pack.getKind(), pack.getPrice(), pack.getPurchaseLimit(), pack.getStatus());
				} else {
					id = pack.getId();
					if (Sql.update(conn, "UPDATE package SET event_id = ?, name = ?, kind = ?, price = ?,"
							+ " purchase_limit = ?, status = ? WHERE package_id = ? AND game_id = ?", pack.getEventId(),
							pack.getName(), pack.getKind(), pack.getPrice(), pack.getPurchaseLimit(), pack.getStatus(),
							id, pack.getGameId()) == 0) {
						throw new SQLException("없는 패키지입니다.");
					}
					Sql.update(conn, "DELETE FROM package_schedule WHERE package_id = ?", id);
					Sql.update(conn, "DELETE FROM package_item WHERE package_id = ?", id);
				}
				for (ScheduleVO s : pack.getSchedules().values()) {
					Sql.update(conn, "INSERT INTO package_schedule (package_id, server_id, start_at, end_at, confirmed)"
							+ " VALUES (?, ?, ?, ?, ?)", id, s.getServerId(), Timestamp.valueOf(s.getStartAt()),
							s.getEndAt() == null ? null : Timestamp.valueOf(s.getEndAt()), s.isConfirmed());
				}
				for (Map.Entry<Long, Long> item : pack.getItems().entrySet()) {
					Sql.update(conn, "INSERT INTO package_item (package_id, currency_id, amount) VALUES (?, ?, ?)", id,
							item.getKey(), item.getValue());
				}
				conn.commit();
				return id;
			} catch (SQLException e) {
				conn.rollback();
				throw e;
			}
		}
	}

	@Override
	public boolean deleteOrDisable(long packageId) throws SQLException {
		try {
			Sql.update("DELETE FROM package WHERE package_id = ?", packageId);
			return true;
		} catch (SQLException e) {
			if (e.getErrorCode() != CHILD_FOUND) {
				throw e;
			}
			Sql.update("UPDATE package SET status = 'INACTIVE' WHERE package_id = ?", packageId);
			return false;
		}
	}
}
