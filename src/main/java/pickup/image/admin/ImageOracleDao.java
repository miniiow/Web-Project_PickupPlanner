package pickup.image.admin;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import pickup.common.db.Sql;
import pickup.common.util.Option;
import pickup.image.source.BannerArtSource;

/** {@link ImageDao} 의 Oracle 구현 */
public class ImageOracleDao implements ImageDao {

	/** 대상 종류 → [표, 키 열, 게임 열] */
	private static final Map<String, String[]> TARGETS = Map.of(
			"character", new String[] { "game_character", "character_id", "game_id" },
			"banner", new String[] { "banner", "banner_id", "game_id" },
			"currency", new String[] { "currency", "currency_id", "game_id" },
			"game", new String[] { "game", "game_id", "game_id" });

	public static boolean isTarget(String type) {
		return type != null && TARGETS.containsKey(type);
	}

	@Override
	public String findPath(String type, long id, long gameId) {
		String[] t = TARGETS.get(type);
		List<String> list = Sql.query("SELECT NVL(image_path, ' ') FROM " + t[0] + " WHERE " + t[1] + " = ? AND " + t[2] + " = ?",
				rs -> rs.getString(1).trim(), id, gameId);
		return list.isEmpty() ? null : list.get(0);
	}

	@Override
	public void updatePath(String type, long id, long gameId, String path) throws SQLException {
		String[] t = TARGETS.get(type);
		Sql.update("UPDATE " + t[0] + " SET image_path = ? WHERE " + t[1] + " = ? AND " + t[2] + " = ?", path, id, gameId);
	}

	@Override
	public List<ImageRow> findImages(long gameId) {
		String sql = "SELECT 'game' AS type, game_id AS id, name, image_path FROM game WHERE game_id = ? AND image_path IS NOT NULL"
				+ " UNION ALL SELECT 'currency', currency_id, name, image_path FROM currency WHERE game_id = ? AND image_path IS NOT NULL"
				+ " UNION ALL SELECT 'banner', banner_id, name, image_path FROM banner WHERE game_id = ? AND image_path IS NOT NULL"
				+ " UNION ALL SELECT 'character', character_id, name, image_path FROM game_character WHERE game_id = ? AND image_path IS NOT NULL"
				+ " ORDER BY 1, 3";
		return Sql.query(sql, rs -> new ImageRow(rs.getString(1), rs.getLong(2), rs.getString(3), rs.getString(4)),
				gameId, gameId, gameId, gameId);
	}

	@Override
	public int countCharacters(long gameId) {
		return Sql.query("SELECT COUNT(*) FROM game_character WHERE game_id = ?", rs -> rs.getInt(1), gameId).get(0);
	}

	@Override
	public List<Option> findBanners(long gameId) {
		return Sql.query("SELECT banner_id, name FROM banner WHERE game_id = ? ORDER BY banner_id DESC",
				rs -> new Option(rs.getLong(1), rs.getString(2)), gameId);
	}

	@Override
	public List<Option> findCurrencies(long gameId) {
		return Sql.query("SELECT currency_id, name FROM currency WHERE game_id = ? ORDER BY sort_order, currency_id",
				rs -> new Option(rs.getLong(1), rs.getString(2)), gameId);
	}

	@Override
	public List<Long> findCharacterIds(long gameId, String name) {
		return Sql.query("SELECT character_id FROM game_character WHERE game_id = ? AND name = ?",
				rs -> rs.getLong(1), gameId, name);
	}

	@Override
	public List<ImportTarget> findImportTargets(String type, long gameId, boolean onlyMissing) {
		String[] t = TARGETS.get(type);
		return Sql.query("SELECT " + t[1] + ", external_id, name, image_path FROM " + t[0] + " WHERE " + t[2]
				+ " = ? AND external_id IS NOT NULL" + (onlyMissing ? " AND image_path IS NULL" : "")
				+ " ORDER BY " + t[1],
				rs -> new ImportTarget(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4)), gameId);
	}

	@Override
	public List<BannerRow> findBannerSchedules(long gameId) {
		return Sql.query("SELECT b.banner_id, v.code, t.code, b.name, s.start_at, b.image_path FROM banner b"
				+ " JOIN banner_type t ON t.banner_type_id = b.banner_type_id"
				+ " JOIN banner_schedule s ON s.banner_id = b.banner_id"
				+ " JOIN server v ON v.server_id = s.server_id"
				+ " WHERE b.game_id = ? ORDER BY b.banner_id, v.server_id",
				rs -> new BannerRow(new BannerArtSource.Schedule(rs.getLong(1), rs.getString(2), rs.getString(3),
						rs.getString(4), rs.getTimestamp(5).toLocalDateTime()), rs.getString(6)),
				gameId);
	}

	@Override
	public int countCharactersWithImage(long gameId) {
		return Sql.query("SELECT COUNT(*) FROM game_character WHERE game_id = ? AND image_path IS NOT NULL",
				rs -> rs.getInt(1), gameId).get(0);
	}
}
