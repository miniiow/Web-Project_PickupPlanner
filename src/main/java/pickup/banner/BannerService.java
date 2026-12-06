package pickup.banner;

import java.util.List;

import pickup.common.util.PageResult;
import pickup.game.GameVO;
import pickup.game.ServerVO;

/** 배너 목록(F-59)과 배너 출현 목록(F-60) */
public interface BannerService {

	int PAGE_SIZE = 20;

	List<GameVO> getGames();

	List<ServerVO> getServers(long gameId);

	/** 확률 계산·플래너에서 고를 배너(기준 서버 일정) */
	List<BannerOptionVO> getBannerOptions(long gameId);

	List<BannerTypeVO> getBannerTypes(long gameId);

	PageResult<BannerSummaryVO> searchBanners(BannerSearchVO search);

	/**
	 * 배너의 출현 목록과 캐릭터별 기본 확률. 보이지 않는 배너이면 null.
	 * <p>
	 * 출현 목록이 있는 배너는 그 목록을, 없는 배너는 배너 종류의 기본 출현 풀을 쓴다.
	 * 픽업 캐릭터는 어느 쪽에 있든 픽업으로 보이고, 픽업이 아닌 캐릭터에서는 뺀다.
	 */
	BannerDetailVO getBannerDetail(long bannerId);
}
