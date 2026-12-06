package pickup.gacha.engine;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

import pickup.banner.character.CharacterVO;
import pickup.banner.character.RarityGroupVO;
import pickup.rule.GachaRuleVO;
import pickup.rule.RuleGuaranteeVO;
import pickup.rule.RuleRateVO;

/**
 * 규칙 데이터만으로 뽑기 1회를 정한다(F-10, F-11). 게임 이름으로 나누는 코드는 없다(SYS-004).
 * <ol>
 * <li>보장(PICKUP_ONCE, TARGET_REPEAT)에 걸리면 그 캐릭터로 정한다.</li>
 * <li>아니면 천장으로 올린 확률로 등급을 정한다.</li>
 * <li>등급 안에서 픽업 몫(share_rate)으로 픽업인지 정하고 캐릭터를 고른다. RARITY_BY 보장이 남아 있으면 픽업으로 정한다.</li>
 * <li>천장 횟수, 배너 진행, 보장 사용을 갱신한다.</li>
 * <li>추가 지급(BONUS_ONCE)에 걸리면 결과와 별도로 하나 더 준다.</li>
 * </ol>
 */
public class GachaEngine {

	private static final double HUNDRED = 100.0;

	private final RandomGenerator random;

	public GachaEngine(RandomGenerator random) {
		this.random = random;
	}

	/**
	 * @param groups 배너의 등급별 출현 캐릭터(픽업과 그 밖). 픽업이 아닌 쪽에는 픽업 캐릭터가 없어야 한다.
	 */
	public PullResult pull(GachaRuleVO rule, long bannerId, List<RarityGroupVO> groups, GachaState state) {
		Map<Long, RarityGroupVO> byRarity = new LinkedHashMap<>();
		for (RarityGroupVO group : groups) {
			byRarity.put(group.getRarityId(), group);
		}
		BannerProgress progress = state.progress(bannerId);
		int pullNo = progress.getPullCount() + 1;
		int miss = state.getMissCount(rule, bannerId);

		CharacterVO chosen = null;
		boolean pickup = false;
		String guaranteeNote = null;

		// 1. 횟수로 정해지는 보장
		for (RuleGuaranteeVO g : rule.getGuarantees()) {
			RarityGroupVO group = g.getRarityId() == null ? null : byRarity.get(g.getRarityId());
			if (group == null || group.getPickups().isEmpty()) {
				continue;
			}
			if (g.getKind() == RuleGuaranteeVO.Kind.PICKUP_ONCE
					&& pullNo == g.getTriggerCount() && !progress.isGuaranteeUsed(g.getId())) {
				progress.markGuaranteeUsed(g.getId());
				List<CharacterVO> targets = g.isDistinctFromPrev()
						? notObtained(group.getPickups(), progress)
						: (anyObtained(group.getPickups(), progress) ? List.of() : group.getPickups());
				if (!targets.isEmpty()) {
					chosen = pickWeighted(targets);
				}
			} else if (g.getKind() == RuleGuaranteeVO.Kind.TARGET_REPEAT
					&& progress.getSinceTarget(g.getId()) + 1 >= g.getTriggerCount()) {
				chosen = pickWeighted(group.getPickups());
			}
			if (chosen != null) {
				pickup = true;
				guaranteeNote = g.getDescription();
				break;
			}
		}

		// 2~3. 확률로 정하기
		if (chosen == null) {
			long rarityId = rollRarity(rule, miss);
			RarityGroupVO group = byRarity.get(rarityId);
			if (group == null || group.getTotalCount() == 0) {
				throw new IllegalStateException("나온 등급에 고를 캐릭터가 없습니다. rarity_id=" + rarityId);
			}
			RuleGuaranteeVO rarityBy = pendingRarityBy(rule, rarityId, pullNo, group, progress);
			if (rarityBy != null) {
				progress.markGuaranteeUsed(rarityBy.getId());
				chosen = pickWeighted(group.getPickups());
				pickup = true;
				guaranteeNote = rarityBy.getDescription();
			} else {
				pickup = choosePickup(rule, group);
				chosen = pickWeighted(pickup ? group.getPickups() : group.getOthers());
			}
		}

		// 4. 상태 갱신
		boolean top = chosen.getRarityId() == rule.getPityRarityId();
		state.setMissCount(rule, bannerId, top ? 0 : miss + 1);
		progress.increasePullCount();
		progress.countRarity(chosen.getRarityId());
		progress.recordCharacter(chosen, pickup, pullNo);
		if (pickup) {
			progress.getObtainedPickups().add(chosen.getId());
		}
		for (RuleGuaranteeVO g : rule.getGuarantees()) {
			if (g.getKind() == RuleGuaranteeVO.Kind.TARGET_REPEAT) {
				boolean gotTarget = pickup && g.getRarityId() != null && chosen.getRarityId() == g.getRarityId();
				progress.setSinceTarget(g.getId(), gotTarget ? 0 : progress.getSinceTarget(g.getId()) + 1);
			}
		}
		return new PullResult(pullNo, chosen, pickup, top, guaranteeNote,
				giveBonuses(rule, byRarity, progress, pullNo));
	}

	/** 5. 추가 지급. 천장 횟수, 뽑은 횟수, 다른 보장은 바꾸지 않는다. */
	private static List<PullResult.Bonus> giveBonuses(GachaRuleVO rule, Map<Long, RarityGroupVO> byRarity,
			BannerProgress progress, int pullNo) {
		List<PullResult.Bonus> bonuses = new ArrayList<>();
		for (RuleGuaranteeVO g : rule.getGuarantees()) {
			if (g.getKind() != RuleGuaranteeVO.Kind.BONUS_ONCE || pullNo != g.getTriggerCount()
					|| progress.isGuaranteeUsed(g.getId())) {
				continue;
			}
			RarityGroupVO group = g.getRarityId() == null ? null : byRarity.get(g.getRarityId());
			if (group == null || group.getPickups().isEmpty()) {
				continue;
			}
			CharacterVO gift = group.getPickups().get(0);
			progress.markGuaranteeUsed(g.getId());
			progress.countRarity(gift.getRarityId());
			progress.recordCharacter(gift, true, pullNo);
			progress.getObtainedPickups().add(gift.getId());
			bonuses.add(new PullResult.Bonus(gift.getId(), gift.getName(), gift.getRarityName(), gift.getRankNo(),
					gift.getImagePath(), g.getDescription()));
		}
		return bonuses;
	}

	/**
	 * 천장 횟수(miss)를 반영한 등급별 확률(%). 높은 등급부터.
	 * 천장 등급은 시작 횟수를 넘긴 만큼 오르고(최대 100), 나머지 등급은 남은 확률을 원래 비율대로 나눈다.
	 */
	public static Map<Long, Double> currentRates(GachaRuleVO rule, int miss) {
		double pityBase = 0;
		double otherBaseSum = 0;
		for (RuleRateVO rate : rule.getRates()) {
			if (rate.getRarityId() == rule.getPityRarityId()) {
				pityBase = rate.getBaseRate().doubleValue();
			} else {
				otherBaseSum += rate.getBaseRate().doubleValue();
			}
		}
		int over = Math.max(0, miss - rule.getPityStartCount() + 1);
		double step = rule.getPityStepRate() == null ? 0 : rule.getPityStepRate().doubleValue();
		double pityRate = Math.min(HUNDRED, pityBase + step * over);
		double rest = HUNDRED - pityRate;

		Map<Long, Double> rates = new LinkedHashMap<>();
		for (RuleRateVO rate : rule.getRates()) {
			if (rate.getRarityId() == rule.getPityRarityId()) {
				rates.put(rate.getRarityId(), pityRate);
			} else {
				double base = rate.getBaseRate().doubleValue();
				rates.put(rate.getRarityId(), otherBaseSum == 0 ? 0 : rest * base / otherBaseSum);
			}
		}
		return rates;
	}

	/**
	 * 천장 등급 확률이 100% 가 되는 뽑기가 몇 번째인지(명일방주 99). 확률이 오르지 않는 규칙이면 null.
	 * 시작 상태의 천장 횟수는 이 값보다 작아야 한다(F-12).
	 */
	public static Integer pityCeiling(GachaRuleVO rule) {
		double step = rule.getPityStepRate() == null ? 0 : rule.getPityStepRate().doubleValue();
		if (step <= 0) {
			return null;
		}
		RuleRateVO pity = rule.rateOf(rule.getPityRarityId());
		double base = pity == null ? 0 : pity.getBaseRate().doubleValue();
		int over = (int) Math.ceil((HUNDRED - base) / step);
		int miss = rule.getPityStartCount() - 1 + Math.max(0, over);
		return Math.max(miss, 0) + 1;
	}

	private long rollRarity(GachaRuleVO rule, int miss) {
		Map<Long, Double> rates = currentRates(rule, miss);
		double roll = random.nextDouble() * HUNDRED;
		double cumulative = 0;
		Long last = null;
		for (Map.Entry<Long, Double> entry : rates.entrySet()) {
			if (entry.getValue() <= 0) {
				continue;
			}
			cumulative += entry.getValue();
			last = entry.getKey();
			if (roll < cumulative) {
				return entry.getKey();
			}
		}
		if (last == null) {
			throw new IllegalStateException("확률이 0 보다 큰 등급이 없습니다.");
		}
		return last; // 소수 오차로 끝까지 온 경우
	}

	/** 등급 안에서 픽업인지 정한다. 한쪽이 비어 있으면 다른 쪽으로 정한다. */
	private boolean choosePickup(GachaRuleVO rule, RarityGroupVO group) {
		if (group.getPickups().isEmpty()) {
			return false;
		}
		if (group.getOthers().isEmpty()) {
			return true;
		}
		RuleRateVO rate = rule.rateOf(group.getRarityId());
		BigDecimal share = rate == null ? BigDecimal.ZERO : rate.getShareRate();
		return random.nextDouble() * HUNDRED < share.doubleValue();
	}

	/** 아직 쓰지 않은 RARITY_BY 보장이 이 뽑기에 걸리는지 */
	private static RuleGuaranteeVO pendingRarityBy(GachaRuleVO rule, long rarityId, int pullNo, RarityGroupVO group,
			BannerProgress progress) {
		if (group.getPickups().isEmpty()) {
			return null;
		}
		for (RuleGuaranteeVO g : rule.getGuarantees()) {
			if (g.getKind() == RuleGuaranteeVO.Kind.RARITY_BY
					&& g.getRarityId() != null && g.getRarityId() == rarityId
					&& pullNo > g.getTriggerCount()
					&& !progress.isGuaranteeUsed(g.getId())
					&& !anyObtained(group.getPickups(), progress)) {
				return g;
			}
		}
		return null;
	}

	private static boolean anyObtained(List<CharacterVO> pickups, BannerProgress progress) {
		for (CharacterVO pickup : pickups) {
			if (progress.getObtainedPickups().contains(pickup.getId())) {
				return true;
			}
		}
		return false;
	}

	private static List<CharacterVO> notObtained(List<CharacterVO> pickups, BannerProgress progress) {
		List<CharacterVO> list = new ArrayList<>();
		for (CharacterVO pickup : pickups) {
			if (!progress.getObtainedPickups().contains(pickup.getId())) {
				list.add(pickup);
			}
		}
		return list;
	}

	/** 픽업은 banner_pickup.weight, 그 밖은 banner_avail.weight 비율로 고른다. */
	private CharacterVO pickWeighted(List<CharacterVO> list) {
		double total = 0;
		for (CharacterVO c : list) {
			total += c.getWeight().doubleValue();
		}
		double roll = random.nextDouble() * total;
		double cumulative = 0;
		for (CharacterVO c : list) {
			cumulative += c.getWeight().doubleValue();
			if (roll < cumulative) {
				return c;
			}
		}
		return list.get(list.size() - 1);
	}
}
