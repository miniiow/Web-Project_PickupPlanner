package pickup.event;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import pickup.common.db.DBUtil;
import pickup.common.db.Sql;

/** {@link EventDao} 의 Oracle 구현 */
public class EventOracleDao implements EventDao {

	/** ORA-02292: 다른 행이 가리키고 있다 */
	private static final int CHILD_FOUND = 2292;

	private record Row(long id, long gameId, String name, String status) {
	}

	@Override
	public List<EventVO> findByGame(long gameId) {
		return load("e.game_id = ?", gameId);
	}

	@Override
	public EventVO find(long eventId) {
		List<EventVO> events = load("e.event_id = ?", eventId);
		return events.isEmpty() ? null : events.get(0);
	}

	private List<EventVO> load(String where, long value) {
		List<Row> rows = Sql.query("SELECT e.event_id, e.game_id, e.name, e.status FROM game_event e WHERE " + where
				+ " ORDER BY e.event_id DESC",
				rs -> new Row(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getString(4)), value);
		Map<Long, Map<Long, ScheduleVO>> schedules = new LinkedHashMap<>();
		Sql.query("SELECT s.event_id, s.server_id, s.start_at, s.end_at, s.confirmed FROM event_schedule s"
				+ " JOIN game_event e ON e.event_id = s.event_id WHERE " + where, rs -> {
					ScheduleVO schedule = new ScheduleVO(rs.getLong(2), rs.getTimestamp(3).toLocalDateTime(),
							rs.getTimestamp(4).toLocalDateTime(), "Y".equals(rs.getString(5)));
					return schedules.computeIfAbsent(rs.getLong(1), id -> new LinkedHashMap<>())
							.put(schedule.getServerId(), schedule);
				}, value);
		Map<Long, Map<Long, Long>> rewards = new LinkedHashMap<>();
		Sql.query("SELECT r.event_id, r.currency_id, r.amount FROM event_reward r"
				+ " JOIN game_event e ON e.event_id = r.event_id WHERE " + where,
				rs -> rewards.computeIfAbsent(rs.getLong(1), id -> new LinkedHashMap<>()).put(rs.getLong(2),
						rs.getLong(3)),
				value);

		List<EventVO> events = new ArrayList<>();
		for (Row r : rows) {
			events.add(new EventVO(r.id(), r.gameId(), r.name(), r.status(),
					schedules.getOrDefault(r.id(), Map.of()), rewards.getOrDefault(r.id(), Map.of())));
		}
		return events;
	}

	@Override
	public long save(EventVO event) throws SQLException {
		try (Connection conn = DBUtil.getConnection()) {
			conn.setAutoCommit(false);
			try {
				long id;
				if (event.getId() == null) {
					id = Sql.insert(conn, "INSERT INTO game_event (game_id, name, status) VALUES (?, ?, ?)", "event_id",
							event.getGameId(), event.getName(), event.getStatus());
				} else {
					id = event.getId();
					if (Sql.update(conn, "UPDATE game_event SET name = ?, status = ? WHERE event_id = ? AND game_id = ?",
							event.getName(), event.getStatus(), id, event.getGameId()) == 0) {
						throw new SQLException("없는 이벤트입니다.");
					}
					Sql.update(conn, "DELETE FROM event_schedule WHERE event_id = ?", id);
					Sql.update(conn, "DELETE FROM event_reward WHERE event_id = ?", id);
				}
				for (ScheduleVO s : event.getSchedules().values()) {
					Sql.update(conn, "INSERT INTO event_schedule (event_id, server_id, start_at, end_at, confirmed)"
							+ " VALUES (?, ?, ?, ?, ?)", id, s.getServerId(), Timestamp.valueOf(s.getStartAt()),
							Timestamp.valueOf(s.getEndAt()), s.isConfirmed());
				}
				for (Map.Entry<Long, Long> reward : event.getRewards().entrySet()) {
					Sql.update(conn, "INSERT INTO event_reward (event_id, currency_id, amount) VALUES (?, ?, ?)", id,
							reward.getKey(), reward.getValue());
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
	public boolean deleteOrDisable(long eventId) throws SQLException {
		try {
			Sql.update("DELETE FROM game_event WHERE event_id = ?", eventId);
			return true;
		} catch (SQLException e) {
			if (e.getErrorCode() != CHILD_FOUND) {
				throw e;
			}
			Sql.update("UPDATE game_event SET status = ? WHERE event_id = ?", EventVO.INACTIVE, eventId);
			return false;
		}
	}
}
