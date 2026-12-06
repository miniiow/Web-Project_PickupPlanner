package pickup.gacha;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;

import pickup.banner.BannerDetailVO;
import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.banner.character.CharacterVO;
import pickup.banner.character.RarityGroupVO;
import pickup.common.util.NameCount;
import pickup.gacha.engine.BannerProgress;
import pickup.gacha.engine.GachaEngine;
import pickup.gacha.engine.GachaState;
import pickup.gacha.engine.ObtainedCharacter;
import pickup.gacha.engine.PullResult;
import pickup.game.CurrencyDao;
import pickup.game.CurrencyOracleDao;
import pickup.game.CurrencySetup;
import pickup.rule.GachaRuleVO;
import pickup.rule.RuleDao;
import pickup.rule.RuleGuaranteeVO;
import pickup.rule.RuleOracleDao;
import pickup.rule.RuleRateVO;

/** {@link SimulatorService} 의 기본 구현 */
public class PickupSimulatorService implements SimulatorService {

	private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

	private final BannerService bannerService = new PickupBannerService();
	private final RuleDao ruleDao = new RuleOracleDao();
	private final CurrencyDao currencyDao = new CurrencyOracleDao();

	@Override
	public CurrencySetup getCurrencySetup(long gameId) {
		return currencyDao.findSetup(gameId);
	}

	@Override
	public List<CharacterVO> allPickups(SimBanner banner) {
		List<CharacterVO> list = new ArrayList<>();
		for (RarityGroupVO group : banner.getDetail().getRarityGroups()) {
			list.addAll(group.getPickups());
		}
		return list;
	}

	@Override
	public String applyStart(SimBanner banner, GachaState state, Integer missCount, Integer pullCount,
			Set<Long> obtained) {
		if (!banner.isPullable()) {
			return banner.getProblem();
		}
		Integer ceiling = GachaEngine.pityCeiling(banner.getRule());
		int maxMiss = ceiling == null ? MAX_COUNT : ceiling - 1;
		if (missCount == null || missCount < 0 || missCount > maxMiss) {
			return "천장 횟수는 0부터 " + maxMiss + "까지의 정수로 입력해 주세요.";
		}
		if (pullCount == null || pullCount < 0 || pullCount > MAX_COUNT) {
			return "이 배너에서 뽑은 횟수는 0부터 " + MAX_COUNT + "까지의 정수로 입력해 주세요.";
		}
		Set<Long> pickupIds = new HashSet<>();
		for (CharacterVO pickup : allPickups(banner)) {
			pickupIds.add(pickup.getId());
		}
		if (!pickupIds.containsAll(obtained)) {
			return "이 배너의 픽업 캐릭터가 아닌 값이 있습니다.";
		}
		synchronized (state) {
			state.applyStart(banner.getRule(), banner.getDetail().getId(), missCount, pullCount, obtained,
					banner.getDetail().getRarityGroups());
		}
		return null;
	}

	@Override
	public SimBanner loadBanner(long bannerId) {
		BannerDetailVO detail = bannerService.getBannerDetail(bannerId);
		if (detail == null) {
			return null;
		}
		GachaRuleVO rule = ruleDao.findRule(detail.getRuleId());
		return new SimBanner(detail, rule, checkPullable(detail, rule));
	}

	/** F-10 예외 처리: 규칙이 없거나, 확률 합이 100 이 아니거나, 나올 수 있는 등급에 캐릭터가 없으면 뽑지 않는다. */
	private static String checkPullable(BannerDetailVO detail, GachaRuleVO rule) {
		if (rule == null || rule.getRates().isEmpty()) {
			return "확률 규칙이 등록되지 않은 배너라서 뽑기를 할 수 없습니다.";
		}
		if (rule.getRateSum().compareTo(HUNDRED) != 0) {
			return "등급별 확률의 합이 100%가 아니라서 뽑기를 할 수 없습니다. (합: " + rule.getRateSum().stripTrailingZeros().toPlainString() + "%)";
		}
		for (RuleRateVO rate : rule.getRates()) {
			if (rate.getBaseRate().signum() <= 0) {
				continue;
			}
			RarityGroupVO group = findGroup(detail, rate.getRarityId());
			if (group == null || group.getTotalCount() == 0) {
				return rate.getRarityName() + " 캐릭터가 출현 목록에 없어서 뽑기를 할 수 없습니다.";
			}
		}
		return null;
	}

	@Override
	public List<PullResult> pull(SimBanner banner, GachaState state, int times) {
		if (!banner.isPullable()) {
			throw new IllegalStateException(banner.getProblem());
		}
		GachaEngine engine = new GachaEngine(ThreadLocalRandom.current());
		List<PullResult> results = new ArrayList<>(times);
		synchronized (state) {
			for (int i = 0; i < times; i++) {
				results.add(engine.pull(banner.getRule(), banner.getDetail().getId(),
						banner.getDetail().getRarityGroups(), state));
			}
		}
		return results;
	}

	@Override
	public double nextPityRate(SimBanner banner, GachaState state) {
		GachaRuleVO rule = banner.getRule();
		int miss = state.getMissCount(rule, banner.getDetail().getId());
		Double rate = GachaEngine.currentRates(rule, miss).get(rule.getPityRarityId());
		return rate == null ? 0 : rate;
	}

	@Override
	public List<ObtainedGroup> obtainedGroups(SimBanner banner, BannerProgress progress) {
		// 뽑은 뒤에 이미지를 등록했을 수 있어 지금 출현 목록의 이미지 위치를 쓴다.
		Map<Long, String> images = new HashMap<>();
		for (RarityGroupVO group : banner.getDetail().getRarityGroups()) {
			for (CharacterVO c : group.getPickups()) {
				images.put(c.getId(), c.getImagePath());
			}
			for (CharacterVO c : group.getOthers()) {
				images.put(c.getId(), c.getImagePath());
			}
		}
		Map<Integer, List<ObtainedCharacter>> byRank = new TreeMap<>(Comparator.reverseOrder());
		for (ObtainedCharacter o : progress.getObtainedCharacters().values()) {
			byRank.computeIfAbsent(o.getRankNo(), k -> new ArrayList<>()).add(o.withImagePath(images.get(o.getCharacterId())));
		}
		List<ObtainedGroup> groups = new ArrayList<>();
		for (Map.Entry<Integer, List<ObtainedCharacter>> e : byRank.entrySet()) {
			List<ObtainedCharacter> list = e.getValue();
			list.sort(Comparator.comparing(ObtainedCharacter::isPickup).reversed()
					.thenComparing(Comparator.comparingInt(ObtainedCharacter::getCount).reversed())
					.thenComparingInt(ObtainedCharacter::getFirstPullNo));
			int total = list.stream().mapToInt(ObtainedCharacter::getCount).sum();
			groups.add(new ObtainedGroup(list.get(0).getRarityName(), e.getKey(), total, list));
		}
		return groups;
	}

	@Override
	public List<NameCount> rarityCounts(SimBanner banner, BannerProgress progress) {
		List<NameCount> list = new ArrayList<>();
		Map<Long, Integer> counts = progress.getRarityCounts();
		for (RarityGroupVO group : banner.getDetail().getRarityGroups()) {
			list.add(new NameCount(group.getRarityName(),
					String.valueOf(counts.getOrDefault(group.getRarityId(), 0)), group.getRankNo()));
		}
		return list;
	}

	@Override
	public List<NameCount> guaranteeStatuses(SimBanner banner, BannerProgress progress) {
		List<NameCount> list = new ArrayList<>();
		if (banner.getRule() == null) {
			return list;
		}
		int pulled = progress.getPullCount();
		for (RuleGuaranteeVO g : banner.getRule().getGuarantees()) {
			RarityGroupVO group = g.getRarityId() == null ? null : findGroup(banner.getDetail(), g.getRarityId());
			String rarityName = group == null ? "" : group.getRarityName();
			int rank = group == null ? 0 : group.getRankNo();
			String status;
			if (group == null || group.getPickups().isEmpty()) {
				status = "이 배너에는 해당 등급 픽업이 없어 적용되지 않습니다.";
			} else {
				int obtained = countObtained(group.getPickups(), progress);
				status = switch (g.getKind()) {
					case PICKUP_ONCE -> {
						if (progress.isGuaranteeUsed(g.getId()) || pulled >= g.getTriggerCount()) {
							yield "지났습니다.";
						}
						boolean satisfied = g.isDistinctFromPrev()
								? obtained == group.getPickups().size()
								: obtained > 0;
						yield satisfied
								? "이미 픽업 " + rarityName + "을(를) 얻어 적용할 필요가 없습니다."
								: g.getTriggerCount() + "회째에 적용됩니다. (남은 횟수 " + (g.getTriggerCount() - pulled) + "회)";
					}
					case TARGET_REPEAT -> "대상을 얻지 못하면 " + (g.getTriggerCount() - progress.getSinceTarget(g.getId()))
							+ "회 안에 확정됩니다.";
					case BONUS_ONCE -> {
						String gift = group.getPickups().get(0).getName();
						yield progress.isGuaranteeUsed(g.getId()) || pulled >= g.getTriggerCount()
								? "지났습니다."
								: g.getTriggerCount() + "회째에 " + gift + "을(를) 추가로 받습니다. (남은 횟수 "
										+ (g.getTriggerCount() - pulled) + "회)";
					}
					case RARITY_BY -> {
						if (progress.isGuaranteeUsed(g.getId())) {
							yield "사용했습니다.";
						}
						if (obtained > 0) {
							yield "이미 픽업 " + rarityName + "을(를) 얻었습니다.";
						}
						yield pulled >= g.getTriggerCount()
								? "다음에 나오는 " + rarityName + "은(는) 픽업입니다."
								: "처음 " + g.getTriggerCount() + "회 중 " + (g.getTriggerCount() - pulled) + "회 남았습니다.";
					}
				};
			}
			String name = g.getDescription() == null ? g.getKind().name() : g.getDescription();
			list.add(new NameCount(name, status, rank));
		}
		return list;
	}

	private static int countObtained(List<CharacterVO> pickups, BannerProgress progress) {
		int count = 0;
		for (CharacterVO pickup : pickups) {
			if (progress.getObtainedPickups().contains(pickup.getId())) {
				count++;
			}
		}
		return count;
	}

	private static RarityGroupVO findGroup(BannerDetailVO detail, long rarityId) {
		for (RarityGroupVO group : detail.getRarityGroups()) {
			if (group.getRarityId() == rarityId) {
				return group;
			}
		}
		return null;
	}
}
