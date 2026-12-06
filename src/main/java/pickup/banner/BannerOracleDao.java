package pickup.banner;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import pickup.banner.character.CharacterVO;
import pickup.common.db.DBUtil;
import pickup.common.db.DataAccessException;
import pickup.common.db.Sql;
import pickup.rule.RuleRateVO;

/** {@link BannerDao} 의 Oracle 구현 */
public class BannerOracleDao implements BannerDao {

	/** 관리자가 반영한 배너만 사용자 화면에 보인다(Admin-009). */
	private static final String VISIBLE = "ACTIVE";

	private static final String CHARACTER_COLUMNS =
			"c.character_id, c.name, c.base_released, c.image_path, r.rarity_id, r.name AS rarity_name, r.rank_no";

	// ------------------------------------------------------------
	// 배너 목록 (F-59)
	// ------------------------------------------------------------

	@Override
	public int countBanners(BannerSearchVO search, LocalDateTime now) {
		List<Object> params = new ArrayList<>();
		String sql = "SELECT COUNT(*) " + listFromWhere(search, now, params);
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bind(ps, params);
			try (ResultSet rs = ps.executeQuery()) {
				rs.next();
				return rs.getInt(1);
			}
		} catch (SQLException e) {
			throw new DataAccessException("배너 수 조회 실패", e);
		}
	}

	@Override
	public List<BannerSummaryVO> findBanners(BannerSearchVO search, LocalDateTime now, int offset, int size) {
		List<Object> params = new ArrayList<>();
		String sql = "SELECT b.banner_id, b.name, b.note, bt.code AS type_code, bt.name AS type_name, "
				+ "s.start_at, s.end_at, s.confirmed, b.image_path "
				+ listFromWhere(search, now, params)
				+ " ORDER BY s.start_at DESC, b.banner_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
		params.add(offset);
		params.add(size);

		List<BannerSummaryVO> list = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bind(ps, params);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					BannerSummaryVO summary = new BannerSummaryVO(rs.getLong("banner_id"), rs.getString("name"), rs.getString("note"),
							rs.getString("type_code"), rs.getString("type_name"),
							toLocal(rs.getTimestamp("start_at")), toLocal(rs.getTimestamp("end_at")),
							"Y".equals(rs.getString("confirmed")));
					summary.setImagePath(rs.getString("image_path"));
					list.add(summary);
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("배너 목록 조회 실패", e);
		}
		return list;
	}

	private String listFromWhere(BannerSearchVO search, LocalDateTime now, List<Object> params) {
		StringBuilder sql = new StringBuilder()
				.append("FROM banner b ")
				.append("JOIN banner_type bt ON bt.banner_type_id = b.banner_type_id ")
				.append("JOIN banner_schedule s ON s.banner_id = b.banner_id ")
				.append("WHERE b.game_id = ? AND s.server_id = ? AND b.status = ?");
		params.add(search.getGameId());
		params.add(search.getServerId());
		params.add(VISIBLE);

		if (search.getTypeId() != null) {
			sql.append(" AND b.banner_type_id = ?");
			params.add(search.getTypeId());
		}
		if (search.getKeyword() != null) {
			String like = "%" + escapeLike(search.getKeyword().toLowerCase(Locale.ROOT)) + "%";
			sql.append(" AND (LOWER(b.name) LIKE ? ESCAPE '\\'")
					.append(" OR EXISTS (SELECT 1 FROM banner_pickup p")
					.append(" JOIN game_character c ON c.character_id = p.character_id")
					.append(" WHERE p.banner_id = b.banner_id AND LOWER(c.name) LIKE ? ESCAPE '\\'))");
			params.add(like);
			params.add(like);
		}
		if (search.getPeriod() != null) {
			Timestamp ts = Timestamp.valueOf(now);
			switch (search.getPeriod()) {
				case CURRENT -> {
					sql.append(" AND s.start_at <= ? AND s.end_at >= ?");
					params.add(ts);
					params.add(ts);
				}
				case UPCOMING -> {
					sql.append(" AND s.start_at > ?");
					params.add(ts);
				}
				case ENDED -> {
					sql.append(" AND s.end_at < ?");
					params.add(ts);
				}
			}
		}
		return sql.toString();
	}

	private static String escapeLike(String value) {
		return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}

	// ------------------------------------------------------------
	// 픽업
	// ------------------------------------------------------------

	@Override
	public Map<Long, List<CharacterVO>> findPickups(Collection<Long> bannerIds) {
		Map<Long, List<CharacterVO>> map = new LinkedHashMap<>();
		if (bannerIds.isEmpty()) {
			return map;
		}
		String marks = String.join(",", java.util.Collections.nCopies(bannerIds.size(), "?"));
		String sql = "SELECT p.banner_id, p.weight, " + CHARACTER_COLUMNS
				+ " FROM banner_pickup p"
				+ " JOIN game_character c ON c.character_id = p.character_id"
				+ " JOIN rarity r ON r.rarity_id = c.rarity_id"
				+ " WHERE p.banner_id IN (" + marks + ")"
				+ " ORDER BY p.banner_id, r.rank_no DESC, p.sort_order, c.character_id";
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bind(ps, new ArrayList<>(bannerIds));
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					CharacterVO info = readCharacter(rs);
					info.setPickup(true);
					info.setWeight(rs.getBigDecimal("weight"));
					map.computeIfAbsent(rs.getLong("banner_id"), k -> new ArrayList<>()).add(info);
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("픽업 캐릭터 조회 실패", e);
		}
		return map;
	}

	// ------------------------------------------------------------
	// 배너 상세 (F-60)
	// ------------------------------------------------------------

	@Override
	public BannerDetailVO findBanner(long bannerId) {
		String sql = "SELECT b.banner_id, b.game_id, g.name AS game_name, b.name, b.note,"
				+ " bt.code AS type_code, bt.name AS type_name, bt.pool_code,"
				+ " b.rule_id, gr.name AS rule_name, b.image_path"
				+ " FROM banner b"
				+ " JOIN game g ON g.game_id = b.game_id"
				+ " JOIN banner_type bt ON bt.banner_type_id = b.banner_type_id"
				+ " JOIN gacha_rule gr ON gr.rule_id = b.rule_id"
				+ " WHERE b.banner_id = ? AND b.status = ?";
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, bannerId);
			ps.setString(2, VISIBLE);
			try (ResultSet rs = ps.executeQuery()) {
				if (!rs.next()) {
					return null;
				}
				BannerDetailVO detail = new BannerDetailVO(rs.getLong("banner_id"), rs.getLong("game_id"), rs.getString("game_name"),
						rs.getString("name"), rs.getString("note"), rs.getString("type_code"),
						rs.getString("type_name"), rs.getLong("rule_id"), rs.getString("rule_name"),
						rs.getString("pool_code"));
				detail.setImagePath(rs.getString("image_path"));
				return detail;
			}
		} catch (SQLException e) {
			throw new DataAccessException("배너 조회 실패", e);
		}
	}

	@Override
	public List<BannerScheduleVO> findSchedules(long bannerId) {
		String sql = "SELECT sv.code, sv.name, sv.is_base, s.start_at, s.end_at, s.confirmed"
				+ " FROM banner_schedule s JOIN server sv ON sv.server_id = s.server_id"
				+ " WHERE s.banner_id = ? ORDER BY sv.is_base DESC, sv.server_id";
		List<BannerScheduleVO> list = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, bannerId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					list.add(new BannerScheduleVO(rs.getString("code"), rs.getString("name"),
							"Y".equals(rs.getString("is_base")),
							toLocal(rs.getTimestamp("start_at")), toLocal(rs.getTimestamp("end_at")),
							"Y".equals(rs.getString("confirmed"))));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("배너 일정 조회 실패", e);
		}
		return list;
	}

	@Override
	public List<RuleRateVO> findRuleRates(long ruleId) {
		String sql = "SELECT r.rarity_id, r.name, r.rank_no, rr.base_rate, rr.share_rate"
				+ " FROM rule_rate rr JOIN rarity r ON r.rarity_id = rr.rarity_id"
				+ " WHERE rr.rule_id = ? ORDER BY r.rank_no DESC";
		List<RuleRateVO> list = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, ruleId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					list.add(new RuleRateVO(rs.getLong("rarity_id"), rs.getString("name"), rs.getInt("rank_no"),
							rs.getBigDecimal("base_rate"), rs.getBigDecimal("share_rate")));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("확률 규칙 조회 실패", e);
		}
		return list;
	}

	@Override
	public boolean hasAvailList(long bannerId) {
		String sql = "SELECT COUNT(*) FROM banner_avail WHERE banner_id = ?";
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, bannerId);
			try (ResultSet rs = ps.executeQuery()) {
				rs.next();
				return rs.getInt(1) > 0;
			}
		} catch (SQLException e) {
			throw new DataAccessException("출현 목록 확인 실패", e);
		}
	}

	@Override
	public List<CharacterVO> findAvailCharacters(long bannerId) {
		String sql = "SELECT a.weight, " + CHARACTER_COLUMNS
				+ " FROM banner_avail a"
				+ " JOIN game_character c ON c.character_id = a.character_id"
				+ " JOIN rarity r ON r.rarity_id = c.rarity_id"
				+ " WHERE a.banner_id = ? AND c.active = 'Y'"
				+ " ORDER BY r.rank_no DESC, c.name";
		List<CharacterVO> list = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setLong(1, bannerId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					CharacterVO info = readCharacter(rs);
					info.setWeight(rs.getBigDecimal("weight"));
					list.add(info);
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("출현 목록 조회 실패", e);
		}
		return list;
	}

	@Override
	public List<CharacterVO> findPoolCharacters(long gameId, String poolCode) {
		String sql = "SELECT " + CHARACTER_COLUMNS
				+ " FROM character_pool cp"
				+ " JOIN game_character c ON c.character_id = cp.character_id"
				+ " JOIN rarity r ON r.rarity_id = c.rarity_id"
				+ " WHERE c.game_id = ? AND cp.pool_code = ? AND c.active = 'Y'"
				+ " ORDER BY r.rank_no DESC, c.name";
		return findCharacters(sql, "출현 풀 조회 실패", gameId, poolCode);
	}

	private List<CharacterVO> findCharacters(String sql, String failMessage, Object... args) {
		List<CharacterVO> list = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bind(ps, List.of(args));
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					list.add(readCharacter(rs));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException(failMessage, e);
		}
		return list;
	}

	// ------------------------------------------------------------
	// 공통
	// ------------------------------------------------------------

	private static CharacterVO readCharacter(ResultSet rs) throws SQLException {
		CharacterVO info = new CharacterVO(rs.getLong("character_id"), rs.getString("name"), rs.getLong("rarity_id"),
				rs.getString("rarity_name"), rs.getInt("rank_no"), "Y".equals(rs.getString("base_released")));
		info.setImagePath(rs.getString("image_path"));
		return info;
	}

	private static void bind(PreparedStatement ps, List<?> params) throws SQLException {
		for (int i = 0; i < params.size(); i++) {
			ps.setObject(i + 1, params.get(i));
		}
	}

	private static LocalDateTime toLocal(Timestamp ts) {
		return ts == null ? null : ts.toLocalDateTime();
	}

	@Override
	public List<BannerOptionVO> findOptions(long gameId) {
		String sql = "SELECT b.banner_id, b.name, bt.name AS type_name, s.start_at, s.end_at, s.confirmed, b.image_path"
				+ " FROM banner b"
				+ " JOIN banner_type bt ON bt.banner_type_id = b.banner_type_id"
				+ " JOIN banner_schedule s ON s.banner_id = b.banner_id"
				+ " JOIN server sv ON sv.server_id = s.server_id AND sv.is_base = 'Y'"
				+ " WHERE b.game_id = ? AND b.status = ?"
				+ " ORDER BY s.start_at DESC, b.banner_id DESC";
		return Sql.query(sql, rs -> new BannerOptionVO(rs.getLong("banner_id"), rs.getString("name"),
				rs.getString("type_name"), toLocal(rs.getTimestamp("start_at")), toLocal(rs.getTimestamp("end_at")),
				"Y".equals(rs.getString("confirmed")), rs.getString("image_path")), gameId, VISIBLE);
	}
}
