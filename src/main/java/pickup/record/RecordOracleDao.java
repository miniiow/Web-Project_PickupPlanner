package pickup.record;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import pickup.common.db.DataAccessException;
import pickup.common.db.Sql;
import pickup.common.util.Option;
import pickup.gacha.engine.PullResult;

/** {@link RecordDao} 의 Oracle 구현 */
public class RecordOracleDao implements RecordDao {

	private static final String RECORD_SELECT =
			"SELECT r.record_id, r.game_id, g.name AS game_name, r.banner_id, b.name AS banner_name, r.drawn_at,"
					+ " r.pull_count, r.start_miss_count, r.start_pull_count, r.mode_code,"
					+ " (SELECT COUNT(*) FROM sim_result s JOIN rarity ra ON ra.rarity_id = s.rarity_id"
					+ "  WHERE s.record_id = r.record_id AND ra.is_top = 'Y') AS top_count,"
					+ " (SELECT COUNT(*) FROM sim_result s WHERE s.record_id = r.record_id AND s.is_pickup = 'Y')"
					+ "  AS pickup_count"
					+ " FROM sim_record r JOIN game g ON g.game_id = r.game_id JOIN banner b ON b.banner_id = r.banner_id";

	@Override
	public void insert(Connection conn, long memberId, RecordDraft draft) throws SQLException {
		long recordId = Sql.insert(conn,
				"INSERT INTO sim_record (member_id, game_id, banner_id, pull_count, start_miss_count, start_pull_count,"
						+ " mode_code) VALUES (?, ?, ?, ?, ?, ?, ?)",
				"record_id", memberId, draft.gameId(), draft.bannerId(), draft.results().size(),
				draft.startMissCount(), draft.startPullCount(), draft.mode());
		int seq = 1;
		for (PullResult r : draft.results()) {
			Sql.update(conn,
					"INSERT INTO sim_result (record_id, seq, character_id, rarity_id, is_pickup) VALUES (?, ?, ?, ?, ?)",
					recordId, seq++, r.getCharacterId(), r.getRarityId(), r.isPickup());
		}
	}

	@Override
	public int count(long memberId) {
		return Sql.query("SELECT COUNT(*) FROM sim_record WHERE member_id = ?", rs -> rs.getInt(1), memberId).get(0);
	}

	@Override
	public List<RecordRow> findByMember(long memberId, int offset, int size) {
		return Sql.query(RECORD_SELECT + " WHERE r.member_id = ? ORDER BY r.drawn_at DESC, r.record_id DESC"
				+ " OFFSET ? ROWS FETCH NEXT ? ROWS ONLY", RecordOracleDao::row, memberId, offset, size);
	}

	@Override
	public RecordRow find(long memberId, long recordId) {
		List<RecordRow> rows = Sql.query(RECORD_SELECT + " WHERE r.member_id = ? AND r.record_id = ?",
				RecordOracleDao::row, memberId, recordId);
		return rows.isEmpty() ? null : rows.get(0);
	}

	private static RecordRow row(ResultSet rs) throws SQLException {
		return new RecordRow(rs.getLong("record_id"), rs.getLong("game_id"), rs.getString("game_name"),
				rs.getLong("banner_id"), rs.getString("banner_name"), rs.getTimestamp("drawn_at").toLocalDateTime(),
				rs.getInt("pull_count"), rs.getInt("start_miss_count"), rs.getInt("start_pull_count"),
				rs.getString("mode_code"), rs.getInt("top_count"), rs.getInt("pickup_count"));
	}

	@Override
	public List<ResultRow> findResults(long recordId) {
		return Sql.query(
				"SELECT s.seq, c.name, ra.name AS rarity_name, ra.rank_no, s.is_pickup, c.base_released, c.image_path"
						+ " FROM sim_result s JOIN game_character c ON c.character_id = s.character_id"
						+ " JOIN rarity ra ON ra.rarity_id = s.rarity_id WHERE s.record_id = ? ORDER BY s.seq",
				rs -> new ResultRow(rs.getInt("seq"), rs.getString("name"), rs.getString("rarity_name"),
						rs.getInt("rank_no"), "Y".equals(rs.getString("is_pickup")),
						"Y".equals(rs.getString("base_released")), rs.getString("image_path")),
				recordId);
	}

	@Override
	public boolean delete(long memberId, long recordId) {
		try {
			// sim_result 는 ON DELETE CASCADE 로 함께 지워진다.
			return Sql.update("DELETE FROM sim_record WHERE member_id = ? AND record_id = ?", memberId, recordId) > 0;
		} catch (SQLException e) {
			throw new DataAccessException("기록 삭제 실패", e);
		}
	}

	@Override
	public List<Option> findRecordedTypes(long memberId) {
		return Sql.query("SELECT DISTINCT bt.banner_type_id, g.name || ' - ' || bt.name AS label"
				+ " FROM sim_record r JOIN banner b ON b.banner_id = r.banner_id"
				+ " JOIN banner_type bt ON bt.banner_type_id = b.banner_type_id"
				+ " JOIN game g ON g.game_id = bt.game_id WHERE r.member_id = ? ORDER BY bt.banner_type_id",
				rs -> new Option(rs.getLong(1), rs.getString(2)), memberId);
	}

	@Override
	public List<Draw> findDraws(long memberId, long bannerTypeId) {
		return Sql.query("SELECT r.record_id, r.start_miss_count, ra.is_top FROM sim_record r"
				+ " JOIN banner b ON b.banner_id = r.banner_id"
				+ " JOIN sim_result s ON s.record_id = r.record_id"
				+ " JOIN rarity ra ON ra.rarity_id = s.rarity_id"
				+ " WHERE r.member_id = ? AND b.banner_type_id = ? ORDER BY r.drawn_at, r.record_id, s.seq",
				rs -> new Draw(rs.getLong(1), rs.getInt(2), "Y".equals(rs.getString(3))), memberId, bannerTypeId);
	}

	@Override
	public List<RarityCount> countByRarity(long memberId, long bannerTypeId) {
		return Sql.query("SELECT ra.rarity_id, ra.name, ra.rank_no, COUNT(*) FROM sim_record r"
				+ " JOIN banner b ON b.banner_id = r.banner_id"
				+ " JOIN sim_result s ON s.record_id = r.record_id"
				+ " JOIN rarity ra ON ra.rarity_id = s.rarity_id"
				+ " WHERE r.member_id = ? AND b.banner_type_id = ?"
				+ " GROUP BY ra.rarity_id, ra.name, ra.rank_no ORDER BY ra.rank_no DESC",
				rs -> new RarityCount(rs.getLong(1), rs.getString(2), rs.getInt(3), rs.getInt(4)),
				memberId, bannerTypeId);
	}
}
