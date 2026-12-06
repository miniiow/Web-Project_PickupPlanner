package pickup.banner;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import pickup.banner.character.CharacterVO;
import pickup.rule.RuleRateVO;

/** 배너, 배너 일정, 픽업, 출현 목록 조회 */
public interface BannerDao {

	int countBanners(BannerSearchVO search, LocalDateTime now);

	/** 시작일이 늦은 배너부터 */
	List<BannerSummaryVO> findBanners(BannerSearchVO search, LocalDateTime now, int offset, int size);

	/** 배너별 픽업 캐릭터. 높은 등급, 정해 둔 순서대로 */
	Map<Long, List<CharacterVO>> findPickups(Collection<Long> bannerIds);

	/** 사용자 화면에 보이는 배너만 찾는다. 없으면 null */
	BannerDetailVO findBanner(long bannerId);

	/** 기준 서버 일정을 먼저 놓는다. */
	List<BannerScheduleVO> findSchedules(long bannerId);

	/** 높은 등급부터 */
	List<RuleRateVO> findRuleRates(long ruleId);

	/** 사용자 화면에 보이는 배너 중 기준 서버 일정이 있는 것. 시작일이 늦은 것부터 */
	List<BannerOptionVO> findOptions(long gameId);

	boolean hasAvailList(long bannerId);

	/** 배너별 출현 목록(banner_avail). 픽업 캐릭터도 들어 있다. */
	List<CharacterVO> findAvailCharacters(long bannerId);

	/** 배너 종류의 기본 출현 풀(character_pool) */
	List<CharacterVO> findPoolCharacters(long gameId, String poolCode);
}
