package pickup.banner;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import pickup.banner.character.CharacterVO;
import pickup.banner.character.RarityGroupVO;
import pickup.common.util.PageResult;
import pickup.game.GameDao;
import pickup.game.GameOracleDao;
import pickup.game.GameVO;
import pickup.game.ServerVO;
import pickup.rule.RuleRateVO;

/** {@link BannerService} 의 기본 구현 */
public class PickupBannerService implements BannerService {

	private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
	private static final int RATE_SCALE = 6;

	private final GameDao gameDao = new GameOracleDao();
	private final BannerDao bannerDao = new BannerOracleDao();

	@Override
	public List<GameVO> getGames() {
		return gameDao.findActiveGames();
	}

	@Override
	public List<ServerVO> getServers(long gameId) {
		return gameDao.findServers(gameId);
	}

	@Override
	public List<BannerOptionVO> getBannerOptions(long gameId) {
		return bannerDao.findOptions(gameId);
	}

	@Override
	public List<BannerTypeVO> getBannerTypes(long gameId) {
		return gameDao.findBannerTypes(gameId);
	}

	@Override
	public PageResult<BannerSummaryVO> searchBanners(BannerSearchVO search) {
		LocalDateTime now = LocalDateTime.now();
		int total = bannerDao.countBanners(search, now);

		// 없는 쪽을 달라고 하면 마지막 쪽을 보여 준다.
		int lastPage = total == 0 ? 1 : (total + PAGE_SIZE - 1) / PAGE_SIZE;
		int page = Math.min(search.getPage(), lastPage);

		List<BannerSummaryVO> banners = bannerDao.findBanners(search, now, (page - 1) * PAGE_SIZE, PAGE_SIZE);
		List<Long> ids = new ArrayList<>();
		for (BannerSummaryVO banner : banners) {
			ids.add(banner.getId());
			banner.setPeriod(periodOf(banner, now));
		}
		Map<Long, List<CharacterVO>> pickups = bannerDao.findPickups(ids);
		for (BannerSummaryVO banner : banners) {
			banner.getPickups().addAll(pickups.getOrDefault(banner.getId(), List.of()));
		}
		return new PageResult<>(banners, page, PAGE_SIZE, total);
	}

	private static BannerSummaryVO.Period periodOf(BannerSummaryVO banner, LocalDateTime now) {
		if (banner.getStartAt() != null && now.isBefore(banner.getStartAt())) {
			return BannerSummaryVO.Period.UPCOMING;
		}
		if (banner.getEndAt() != null && now.isAfter(banner.getEndAt())) {
			return BannerSummaryVO.Period.ENDED;
		}
		return BannerSummaryVO.Period.CURRENT;
	}

	@Override
	public BannerDetailVO getBannerDetail(long bannerId) {
		BannerDetailVO detail = bannerDao.findBanner(bannerId);
		if (detail == null) {
			return null;
		}
		detail.getSchedules().addAll(bannerDao.findSchedules(bannerId));

		List<CharacterVO> pickups = bannerDao.findPickups(List.of(bannerId)).getOrDefault(bannerId, List.of());
		List<CharacterVO> candidates;
		if (bannerDao.hasAvailList(bannerId)) {
			detail.setAvailSource(BannerDetailVO.AvailSource.BANNER);
			candidates = bannerDao.findAvailCharacters(bannerId);
		} else {
			detail.setAvailSource(BannerDetailVO.AvailSource.POOL);
			candidates = bannerDao.findPoolCharacters(detail.getGameId(), detail.getPoolCode());
		}

		// 규칙에 있는 등급 순서대로 묶음을 만든다.
		Map<Long, RarityGroupVO> groups = new LinkedHashMap<>();
		for (RuleRateVO rate : bannerDao.findRuleRates(detail.getRuleId())) {
			groups.put(rate.getRarityId(), new RarityGroupVO(rate.getRarityId(), rate.getRarityName(),
					rate.getRankNo(), rate.getBaseRate(), rate.getShareRate()));
		}

		Set<Long> pickupIds = new HashSet<>();
		for (CharacterVO pickup : pickups) {
			pickupIds.add(pickup.getId());
			groupOf(groups, pickup).getPickups().add(pickup);
		}
		for (CharacterVO candidate : candidates) {
			if (!pickupIds.contains(candidate.getId())) {
				groupOf(groups, candidate).getOthers().add(candidate);
			}
		}

		for (RarityGroupVO group : groups.values()) {
			applyRates(group);
			if (group.getTotalCount() > 0) {
				detail.getRarityGroups().add(group);
			}
		}
		// 규칙에 없는 등급의 캐릭터가 섞여 있어도 등급 순서가 흐트러지지 않게 한다.
		detail.getRarityGroups().sort((a, b) -> Integer.compare(b.getRankNo(), a.getRankNo()));
		return detail;
	}

	/** 규칙에 없는 등급이면 확률 없는 묶음을 새로 만든다. */
	private static RarityGroupVO groupOf(Map<Long, RarityGroupVO> groups, CharacterVO character) {
		return groups.computeIfAbsent(character.getRarityId(), id -> new RarityGroupVO(id,
				character.getRarityName(), character.getRankNo(), null, null));
	}

	/**
	 * 등급 확률을 캐릭터에게 나눈다.
	 * 픽업 캐릭터들은 등급 확률 × 픽업 몫을 가중치(weight)대로 나누고,
	 * 나머지 캐릭터들은 남은 확률을 출현 가중치대로 나눈다(보통 모두 1).
	 * 픽업이 아닌 캐릭터가 없으면 픽업 캐릭터가 등급 확률 전부를 나눈다.
	 */
	static void applyRates(RarityGroupVO group) {
		BigDecimal base = group.getBaseRate();
		if (base == null || group.getTotalCount() == 0) {
			return;
		}
		List<CharacterVO> pickups = group.getPickups();
		List<CharacterVO> others = group.getOthers();

		BigDecimal pickupTotal;
		if (pickups.isEmpty()) {
			pickupTotal = BigDecimal.ZERO;
		} else if (others.isEmpty()) {
			pickupTotal = base;
		} else {
			BigDecimal share = group.getShareRate() == null ? BigDecimal.ZERO : group.getShareRate();
			pickupTotal = base.multiply(share).divide(HUNDRED, RATE_SCALE, RoundingMode.HALF_UP);
		}

		if (!pickups.isEmpty()) {
			BigDecimal weightSum = BigDecimal.ZERO;
			for (CharacterVO pickup : pickups) {
				weightSum = weightSum.add(pickup.getWeight());
			}
			for (CharacterVO pickup : pickups) {
				pickup.setRate(pickupTotal.multiply(pickup.getWeight())
						.divide(weightSum, RATE_SCALE, RoundingMode.HALF_UP));
			}
		}
		if (!others.isEmpty()) {
			BigDecimal rest = base.subtract(pickupTotal);
			BigDecimal weightSum = BigDecimal.ZERO;
			for (CharacterVO other : others) {
				weightSum = weightSum.add(other.getWeight());
			}
			for (CharacterVO other : others) {
				other.setRate(rest.multiply(other.getWeight()).divide(weightSum, RATE_SCALE, RoundingMode.HALF_UP));
			}
		}
	}
}
