package pickup.probability;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import pickup.banner.character.CharacterVO;
import pickup.banner.character.RarityGroupVO;
import pickup.gacha.engine.BannerProgress;
import pickup.gacha.engine.GachaEngine;
import pickup.rule.GachaRuleVO;
import pickup.rule.RuleGuaranteeVO;
import pickup.rule.RuleRateVO;

/**
 * 목표 픽업을 한 번이라도 얻을 확률(F-18). 뽑기를 반복해 어림잡지 않고,
 * (천장 횟수, 얻은 픽업, 쓴 보장, 보장 카운터) 상태별 확률을 뽑기 한 번씩 옮겨 가며 계산한다.
 * <p>
 * 한 번의 뽑기를 정하는 순서는 {@link GachaEngine#pull}과 같아야 한다. 엔진의 규칙을 바꾸면 여기도 바꾼다.
 * 목표를 얻은 상태는 더 따라갈 필요가 없어 결과에 더하고 버린다.
 */
public class ProbabilityCalculator {

	private static final double HUNDRED = 100.0;
	private static final double DONE = 1.0 - 1e-12;

	/** 상태. since 는 TARGET_REPEAT 보장별 카운터 */
	private record State(int miss, long obtained, int used, List<Integer> since) {
	}

	private final GachaRuleVO rule;
	private final Map<Long, RarityGroupVO> groups = new HashMap<>();
	private final Map<Long, Integer> pickupIndex = new HashMap<>();
	private final List<RuleGuaranteeVO> guarantees;
	private final Integer ceiling;
	private final Map<Integer, Map<Long, Double>> rateCache = new HashMap<>();

	private long targetMask;
	private Map<State, Double> next;
	private double reached;

	public ProbabilityCalculator(GachaRuleVO rule, List<RarityGroupVO> rarityGroups) {
		this.rule = rule;
		this.guarantees = rule.getGuarantees();
		this.ceiling = GachaEngine.pityCeiling(rule);
		for (RarityGroupVO group : rarityGroups) {
			groups.put(group.getRarityId(), group);
			for (CharacterVO pickup : group.getPickups()) {
				pickupIndex.put(pickup.getId(), pickupIndex.size());
			}
		}
		if (pickupIndex.size() > 63 || guarantees.size() > 31) {
			throw new IllegalStateException("픽업이나 보장이 너무 많아 계산할 수 없습니다.");
		}
	}

	/**
	 * @param startMiss 시작 천장 횟수
	 * @param start 시작할 때의 배너 진행
	 * @param targets 목표 픽업(하나라도 얻으면 성공)
	 * @return result[n] = n 번 안에 목표를 얻을 확률(0~1), n = 0..maxPulls
	 */
	public double[] cumulative(int startMiss, BannerProgress start, Set<Long> targets, int maxPulls) {
		targetMask = 0;
		for (Long id : targets) {
			targetMask |= bit(id);
		}
		long obtained = 0;
		for (Long id : start.getObtainedPickups()) {
			obtained |= bit(id);
		}
		int used = 0;
		List<Integer> since = new ArrayList<>();
		for (int i = 0; i < guarantees.size(); i++) {
			RuleGuaranteeVO g = guarantees.get(i);
			if (start.isGuaranteeUsed(g.getId())) {
				used |= 1 << i;
			}
			since.add(g.getKind() == RuleGuaranteeVO.Kind.TARGET_REPEAT ? start.getSinceTarget(g.getId()) : 0);
		}

		double[] result = new double[maxPulls + 1];
		Map<State, Double> current = new HashMap<>();
		current.put(new State(clampMiss(startMiss), obtained, used, List.copyOf(since)), 1.0);
		reached = 0;
		for (int n = 1; n <= maxPulls; n++) {
			next = new HashMap<>();
			int pullNo = start.getPullCount() + n;
			for (Map.Entry<State, Double> e : current.entrySet()) {
				step(e.getKey(), e.getValue(), pullNo);
			}
			giveBonuses(start, pullNo);
			current = next;
			result[n] = Math.min(1.0, reached);
			if (reached >= DONE) {
				Arrays.fill(result, n, maxPulls + 1, 1.0);
				break;
			}
			if (current.isEmpty()) {
				Arrays.fill(result, n, maxPulls + 1, result[n]);
				break;
			}
		}
		return result;
	}

	/** 엔진의 추가 지급(BONUS_ONCE). 받는 캐릭터가 목표이면 남은 상태가 모두 성공이다. */
	private void giveBonuses(BannerProgress start, int pullNo) {
		for (RuleGuaranteeVO g : guarantees) {
			if (g.getKind() != RuleGuaranteeVO.Kind.BONUS_ONCE || pullNo != g.getTriggerCount()
					|| start.isGuaranteeUsed(g.getId())) {
				continue;
			}
			RarityGroupVO group = g.getRarityId() == null ? null : groups.get(g.getRarityId());
			if (group == null || group.getPickups().isEmpty()) {
				continue;
			}
			long gift = bit(group.getPickups().get(0).getId());
			if ((gift & targetMask) != 0) {
				for (double p : next.values()) {
					reached += p;
				}
				next.clear();
			} else {
				Map<State, Double> merged = new HashMap<>();
				next.forEach((s, p) -> merged.merge(new State(s.miss(), s.obtained() | gift, s.used(), s.since()), p,
						Double::sum));
				next = merged;
			}
		}
	}

	private long bit(Long characterId) {
		Integer index = pickupIndex.get(characterId);
		return index == null ? 0 : 1L << index;
	}

	/** 확률이 더 바뀌지 않는 천장 횟수는 하나로 묶는다. */
	private int clampMiss(int miss) {
		return ceiling == null ? 0 : Math.min(miss, ceiling);
	}

	private void step(State s, double p, int pullNo) {
		int used = s.used();

		// 1. 횟수로 정해지는 보장
		for (int i = 0; i < guarantees.size(); i++) {
			RuleGuaranteeVO g = guarantees.get(i);
			RarityGroupVO group = g.getRarityId() == null ? null : groups.get(g.getRarityId());
			if (group == null || group.getPickups().isEmpty()) {
				continue;
			}
			if (g.getKind() == RuleGuaranteeVO.Kind.PICKUP_ONCE
					&& pullNo == g.getTriggerCount() && (used & 1 << i) == 0) {
				used |= 1 << i;
				List<CharacterVO> targets = new ArrayList<>();
				boolean any = anyObtained(group, s.obtained());
				for (CharacterVO c : group.getPickups()) {
					if (g.isDistinctFromPrev() ? (s.obtained() & bit(c.getId())) == 0 : !any) {
						targets.add(c);
					}
				}
				if (!targets.isEmpty()) {
					pickups(s, p, used, targets, 1.0);
					return;
				}
			} else if (g.getKind() == RuleGuaranteeVO.Kind.TARGET_REPEAT
					&& s.since().get(i) + 1 >= g.getTriggerCount()) {
				pickups(s, p, used, group.getPickups(), 1.0);
				return;
			}
		}

		// 2~3. 확률로 정하기
		Map<Long, Double> rates = rateCache.computeIfAbsent(s.miss(), m -> GachaEngine.currentRates(rule, m));
		for (Map.Entry<Long, Double> e : rates.entrySet()) {
			double rarityRate = e.getValue() / HUNDRED;
			if (rarityRate <= 0) {
				continue;
			}
			long rarityId = e.getKey();
			RarityGroupVO group = groups.get(rarityId);
			if (group == null || group.getTotalCount() == 0) {
				throw new IllegalStateException("나온 등급에 고를 캐릭터가 없습니다. rarity_id=" + rarityId);
			}
			int rarityBy = pendingRarityBy(rarityId, pullNo, group, s.obtained(), used);
			if (rarityBy >= 0) {
				pickups(s, p, used | 1 << rarityBy, group.getPickups(), rarityRate);
				continue;
			}
			double pickupShare = pickupShare(group);
			if (pickupShare > 0) {
				pickups(s, p, used, group.getPickups(), rarityRate * pickupShare);
			}
			// 픽업이 아닌 캐릭터는 누가 나와도 상태가 같아 그들 사이의 가중치는 계산에 영향이 없다.
			if (pickupShare < 1) {
				advance(s, p * rarityRate * (1 - pickupShare), used, rarityId, 0);
			}
		}
	}

	private double pickupShare(RarityGroupVO group) {
		if (group.getPickups().isEmpty()) {
			return 0;
		}
		if (group.getOthers().isEmpty()) {
			return 1;
		}
		RuleRateVO rate = rule.rateOf(group.getRarityId());
		return rate == null ? 0 : rate.getShareRate().doubleValue() / HUNDRED;
	}

	/** list 중 하나가 weight 비율로 나온다. branch 는 이 갈래로 올 확률 */
	private void pickups(State s, double p, int used, List<CharacterVO> list, double branch) {
		double total = 0;
		for (CharacterVO c : list) {
			total += c.getWeight().doubleValue();
		}
		for (CharacterVO c : list) {
			double q = p * branch * c.getWeight().doubleValue() / total;
			long mine = bit(c.getId());
			if ((mine & targetMask) != 0) {
				reached += q;
			} else {
				advance(s, q, used, c.getRarityId(), mine);
			}
		}
	}

	/** 4. 상태 갱신. pickupBit 가 0 이면 픽업이 아닌 캐릭터 */
	private void advance(State s, double q, int used, long rarityId, long pickupBit) {
		if (q <= 0) {
			return;
		}
		int miss = rarityId == rule.getPityRarityId() ? 0 : clampMiss(s.miss() + 1);
		Integer[] since = s.since().toArray(Integer[]::new);
		for (int i = 0; i < guarantees.size(); i++) {
			RuleGuaranteeVO g = guarantees.get(i);
			if (g.getKind() == RuleGuaranteeVO.Kind.TARGET_REPEAT) {
				boolean got = pickupBit != 0 && g.getRarityId() != null && rarityId == g.getRarityId();
				// 보장 횟수를 넘으면 결과가 같으므로 더 세지 않는다.
				since[i] = got ? 0 : Math.min(since[i] + 1, g.getTriggerCount());
			}
		}
		next.merge(new State(miss, s.obtained() | pickupBit, used, List.of(since)), q, Double::sum);
	}

	private int pendingRarityBy(long rarityId, int pullNo, RarityGroupVO group, long obtained, int used) {
		if (group.getPickups().isEmpty()) {
			return -1;
		}
		for (int i = 0; i < guarantees.size(); i++) {
			RuleGuaranteeVO g = guarantees.get(i);
			if (g.getKind() == RuleGuaranteeVO.Kind.RARITY_BY
					&& g.getRarityId() != null && g.getRarityId() == rarityId
					&& pullNo > g.getTriggerCount() && (used & 1 << i) == 0
					&& !anyObtained(group, obtained)) {
				return i;
			}
		}
		return -1;
	}

	private boolean anyObtained(RarityGroupVO group, long obtained) {
		for (CharacterVO c : group.getPickups()) {
			if ((obtained & bit(c.getId())) != 0) {
				return true;
			}
		}
		return false;
	}
}
