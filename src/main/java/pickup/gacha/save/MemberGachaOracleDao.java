package pickup.gacha.save;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import pickup.banner.character.CharacterVO;
import pickup.banner.character.RarityGroupVO;
import pickup.common.db.Sql;
import pickup.gacha.SimBanner;
import pickup.gacha.engine.BannerProgress;
import pickup.gacha.engine.GachaState;
import pickup.gacha.engine.ObtainedCharacter;
import pickup.rule.GachaRuleVO;
import pickup.rule.RuleGuaranteeVO;

/** {@link MemberGachaDao} 의 Oracle 구현 */
public class MemberGachaOracleDao implements MemberGachaDao {

	private record Use(long guaranteeId, int used, int since) {
	}

	private record Obtained(long characterId, boolean pickup, int count, int firstPullNo) {
	}

	@Override
	public void load(long memberId, SimBanner banner, GachaState state) {
		long bannerId = banner.getDetail().getId();
		GachaRuleVO rule = banner.getRule();
		List<int[]> rows = Sql.query(
				"SELECT pull_count, miss_count FROM banner_progress WHERE member_id = ? AND banner_id = ?",
				rs -> new int[] { rs.getInt(1), rs.getInt(2) }, memberId, bannerId);
		int pullCount = rows.isEmpty() ? 0 : rows.get(0)[0];
		int miss = rows.isEmpty() ? 0 : rows.get(0)[1];
		if (rule.isGroupScope()) {
			// 천장 묶음의 횟수는 같은 묶음의 다른 배너와 함께 쓴다(F-11).
			List<Integer> group = Sql.query(
					"SELECT miss_count FROM pity_state WHERE member_id = ? AND pity_group_id = ?",
					rs -> rs.getInt(1), memberId, rule.getPityGroupId());
			miss = group.isEmpty() ? 0 : group.get(0);
		}

		Map<Long, Integer> used = new HashMap<>();
		Map<Long, Integer> since = new HashMap<>();
		for (Use use : Sql.query(
				"SELECT guarantee_id, used_count, since_target FROM banner_guarantee_use"
						+ " WHERE member_id = ? AND banner_id = ?",
				rs -> new Use(rs.getLong(1), rs.getInt(2), rs.getInt(3)), memberId, bannerId)) {
			if (use.used() > 0) {
				used.put(use.guaranteeId(), use.used());
			}
			since.put(use.guaranteeId(), use.since());
		}

		List<Obtained> obtained = Sql.query(
				"SELECT character_id, is_pickup, obtain_count, first_pull_no FROM banner_obtained"
						+ " WHERE member_id = ? AND banner_id = ? ORDER BY first_pull_no, character_id",
				rs -> new Obtained(rs.getLong(1), "Y".equals(rs.getString(2)), rs.getInt(3), rs.getInt(4)),
				memberId, bannerId);
		Set<Long> pickups = new HashSet<>();
		for (Obtained o : obtained) {
			if (o.pickup()) {
				pickups.add(o.characterId());
			}
		}

		BannerProgress progress = BannerProgress.restore(pullCount, used, since, pickups);
		Map<Long, CharacterVO> characters = characters(banner);
		for (Obtained o : obtained) {
			CharacterVO character = characters.get(o.characterId());
			// 횟수가 0 이면 시작 상태에서 "이미 얻은 픽업"으로만 표시한 것이다.
			if (character != null && o.count() > 0) {
				progress.restoreCharacter(character, o.pickup(), o.firstPullNo(), o.count());
			}
		}
		state.restore(rule, bannerId, miss, progress);
	}

	@Override
	public void save(Connection conn, long memberId, SimBanner banner, GachaState state) throws SQLException {
		long bannerId = banner.getDetail().getId();
		GachaRuleVO rule = banner.getRule();
		BannerProgress progress = state.progress(bannerId);
		int miss = state.getMissCount(rule, bannerId);
		int bannerMiss = rule.isGroupScope() ? 0 : miss;

		if (rule.isGroupScope()) {
			Sql.update(conn, "MERGE INTO pity_state t USING (SELECT ? AS member_id, ? AS pity_group_id FROM dual) s"
					+ " ON (t.member_id = s.member_id AND t.pity_group_id = s.pity_group_id)"
					+ " WHEN MATCHED THEN UPDATE SET t.miss_count = ?, t.updated_at = SYSTIMESTAMP"
					+ " WHEN NOT MATCHED THEN INSERT (member_id, pity_group_id, miss_count)"
					+ " VALUES (s.member_id, s.pity_group_id, ?)",
					memberId, rule.getPityGroupId(), miss, miss);
		}
		Sql.update(conn, "MERGE INTO banner_progress t USING (SELECT ? AS member_id, ? AS banner_id FROM dual) s"
				+ " ON (t.member_id = s.member_id AND t.banner_id = s.banner_id)"
				+ " WHEN MATCHED THEN UPDATE SET t.pull_count = ?, t.miss_count = ?, t.updated_at = SYSTIMESTAMP"
				+ " WHEN NOT MATCHED THEN INSERT (member_id, banner_id, pull_count, miss_count)"
				+ " VALUES (s.member_id, s.banner_id, ?, ?)",
				memberId, bannerId, progress.getPullCount(), bannerMiss, progress.getPullCount(), bannerMiss);

		Sql.update(conn, "DELETE FROM banner_guarantee_use WHERE member_id = ? AND banner_id = ?", memberId, bannerId);
		for (RuleGuaranteeVO g : rule.getGuarantees()) {
			int used = progress.getGuaranteeUsedCount(g.getId());
			int since = progress.getSinceTarget(g.getId());
			if (used > 0 || since > 0) {
				Sql.update(conn,
						"INSERT INTO banner_guarantee_use (member_id, banner_id, guarantee_id, used_count, since_target)"
								+ " VALUES (?, ?, ?, ?, ?)",
						memberId, bannerId, g.getId(), used, since);
			}
		}

		Sql.update(conn, "DELETE FROM banner_obtained WHERE member_id = ? AND banner_id = ?", memberId, bannerId);
		String insert = "INSERT INTO banner_obtained (member_id, banner_id, character_id, is_pickup, obtain_count,"
				+ " first_pull_no) VALUES (?, ?, ?, ?, ?, ?)";
		Set<Long> saved = new HashSet<>();
		for (ObtainedCharacter o : progress.getObtainedCharacters().values()) {
			boolean pickup = o.isPickup() || progress.getObtainedPickups().contains(o.getCharacterId());
			Sql.update(conn, insert, memberId, bannerId, o.getCharacterId(), pickup, o.getCount(), o.getFirstPullNo());
			saved.add(o.getCharacterId());
		}
		for (Long id : progress.getObtainedPickups()) {
			if (!saved.contains(id)) {
				Sql.update(conn, insert, memberId, bannerId, id, true, 0, 0);
			}
		}
	}

	private static Map<Long, CharacterVO> characters(SimBanner banner) {
		Map<Long, CharacterVO> map = new HashMap<>();
		for (RarityGroupVO group : banner.getDetail().getRarityGroups()) {
			for (CharacterVO c : group.getPickups()) {
				map.put(c.getId(), c);
			}
			for (CharacterVO c : group.getOthers()) {
				map.put(c.getId(), c);
			}
		}
		return map;
	}
}
