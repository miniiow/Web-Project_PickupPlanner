package pickup.gacha.engine;

import java.io.Serializable;
import java.util.HashMap;
import java.util.List;
import java.util.Set;

import pickup.banner.character.CharacterVO;
import pickup.banner.character.RarityGroupVO;
import pickup.rule.GachaRuleVO;
import pickup.rule.RuleGuaranteeVO;

/**
 * 한 사용자의 뽑기 상태. 비회원은 세션에 둔다(F-15).
 * 천장 횟수는 규칙의 범위에 따라 천장 묶음 또는 배너 단위로 센다(F-11).
 */
public class GachaState implements Serializable {

	private static final long serialVersionUID = 1L;

	private final HashMap<String, Integer> missCounts = new HashMap<>();
	private final HashMap<Long, BannerProgress> progresses = new HashMap<>();

	/** 천장 횟수를 셀 열쇠. GROUP 이면 묶음, BANNER 이면 배너 */
	public static String pityKey(GachaRuleVO rule, long bannerId) {
		return rule.isGroupScope() ? "G" + rule.getPityGroupId() : "B" + bannerId;
	}

	/** 천장 등급을 연속으로 못 뽑은 횟수 */
	public int getMissCount(GachaRuleVO rule, long bannerId) {
		return missCounts.getOrDefault(pityKey(rule, bannerId), 0);
	}

	public void setMissCount(GachaRuleVO rule, long bannerId, int count) {
		missCounts.put(pityKey(rule, bannerId), Math.max(0, count));
	}

	public BannerProgress progress(long bannerId) {
		return progresses.computeIfAbsent(bannerId, id -> new BannerProgress());
	}

	/** 저장해 둔 상태(회원)로 이 배너의 천장 횟수와 진행을 바꾼다(F-16). */
	public void restore(GachaRuleVO rule, long bannerId, int missCount, BannerProgress progress) {
		setMissCount(rule, bannerId, missCount);
		progresses.put(bannerId, progress);
	}

	/** 배너 진행을 지운다. 천장 횟수는 GROUP 범위이면 다른 배너와 함께 쓰므로 그대로 둔다. */
	public void resetBanner(GachaRuleVO rule, long bannerId) {
		progresses.remove(bannerId);
		if (!rule.isGroupScope()) {
			missCounts.remove(pityKey(rule, bannerId));
		}
	}

	/**
	 * 시작 상태를 정한다(F-12). 배너 진행은 새로 만들고, 보장은 입력한 값에 맞춰 이미 지난 것을 사용한 것으로 둔다.
	 *
	 * @param missCount 천장 등급을 연속으로 못 뽑은 횟수
	 * @param pullCount 이 배너에서 이미 뽑은 횟수
	 * @param obtainedPickups 이 배너에서 이미 얻은 픽업 캐릭터
	 * @param groups 배너의 등급별 캐릭터(보장 대상 등급의 픽업을 찾을 때 쓴다)
	 */
	public void applyStart(GachaRuleVO rule, long bannerId, int missCount, int pullCount,
			Set<Long> obtainedPickups, List<RarityGroupVO> groups) {
		setMissCount(rule, bannerId, missCount);

		BannerProgress progress = new BannerProgress();
		progress.setPullCount(pullCount);
		progress.getObtainedPickups().addAll(obtainedPickups);
		for (RuleGuaranteeVO g : rule.getGuarantees()) {
			switch (g.getKind()) {
				case PICKUP_ONCE, BONUS_ONCE -> {
					if (pullCount >= g.getTriggerCount()) {
						progress.markGuaranteeUsed(g.getId());
					}
				}
				case TARGET_REPEAT -> {
					boolean got = false;
					for (RarityGroupVO group : groups) {
						if (g.getRarityId() != null && group.getRarityId() == g.getRarityId()) {
							for (CharacterVO pickup : group.getPickups()) {
								got |= obtainedPickups.contains(pickup.getId());
							}
						}
					}
					// 대상을 얻었으면 0 부터, 아니면 뽑은 횟수부터 센다(보장 횟수에 이미 닿았을 수는 없으므로 그 아래로).
					progress.setSinceTarget(g.getId(), got ? 0 : Math.min(pullCount, g.getTriggerCount() - 1));
				}
				case RARITY_BY -> {
					// 남은 판정은 엔진이 뽑은 횟수와 얻은 픽업으로 한다.
				}
			}
		}
		progresses.put(bannerId, progress);
	}
}
