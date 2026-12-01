package pickup.game;

import java.util.List;

import pickup.banner.BannerTypeVO;

/** 게임과 게임별 기준 데이터(서버, 배너 종류) 조회 */
public interface GameDao {

	List<GameVO> findActiveGames();

	/** 기준 서버를 먼저 놓는다. */
	List<ServerVO> findServers(long gameId);

	List<BannerTypeVO> findBannerTypes(long gameId);
}
