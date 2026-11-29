package pickup.game;

import java.util.List;

import pickup.banner.BannerType;

/** 게임과 게임별 기준 데이터(서버, 배너 종류) 조회 */
public interface GameDao {

	List<Game> findActiveGames();

	/** 기준 서버를 먼저 놓는다. */
	List<Server> findServers(long gameId);

	List<BannerType> findBannerTypes(long gameId);
}
