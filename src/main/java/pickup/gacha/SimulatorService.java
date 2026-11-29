package pickup.gacha;

import java.util.List;
import java.util.Set;

import pickup.banner.character.CharacterInfo;
import pickup.common.util.NameCount;
import pickup.gacha.engine.BannerProgress;
import pickup.gacha.engine.GachaState;
import pickup.gacha.engine.ObtainedCharacter;
import pickup.gacha.engine.PullResult;
import pickup.game.CurrencySetup;

/** 가챠 시뮬레이터: 1회·10회 뽑기(F-08, F-09), 천장·픽업 확률(F-10), 천장 이어짐(F-11) */
public interface SimulatorService {

	/** 시작 상태로 입력할 수 있는 횟수의 최대값 */
	int MAX_COUNT = 9999;

	/** 내 재화로 뽑기(F-14)에 쓰는 재화 설정 */
	CurrencySetup getCurrencySetup(long gameId);

	/** 배너의 모든 픽업 캐릭터. 높은 등급부터 */
	List<CharacterInfo> allPickups(SimBanner banner);

	/**
	 * 시작 상태를 확인하고 적용한다(F-12). 잘못된 값이면 적용하지 않고 이유를 돌려준다.
	 *
	 * @return 문제가 없으면 null
	 */
	String applyStart(SimBanner banner, GachaState state, Integer missCount, Integer pullCount, Set<Long> obtained);

	/** 시뮬레이터에서 쓸 배너. 보이지 않는 배너이면 null */
	SimBanner loadBanner(long bannerId);

	/** times 번 뽑는다. 한 사용자의 상태는 한 번에 한 요청만 바꾼다. */
	List<PullResult> pull(SimBanner banner, GachaState state, int times);

	/** 이번 뽑기에서 천장 등급이 나올 확률(%) */
	double nextPityRate(SimBanner banner, GachaState state);

	/** 이 배너에서 나온 등급별 횟수. 높은 등급부터 */
	List<NameCount> rarityCounts(SimBanner banner, BannerProgress progress);

	/** 획득 목록의 등급 하나: 그 등급에서 나온 캐릭터들 */
	public record ObtainedGroup(String rarityName, int rankNo, int total, List<ObtainedCharacter> characters) {
	}

	/**
	 * 이 배너에서 지금까지 나온 캐릭터를 높은 등급부터 묶는다.
	 * 등급 안에서는 픽업, 많이 나온 순서, 먼저 나온 순서로 놓는다.
	 */
	List<ObtainedGroup> obtainedGroups(SimBanner banner, BannerProgress progress);

	/** 보장마다 지금 어떤 상태인지 글로 나타낸다. */
	List<NameCount> guaranteeStatuses(SimBanner banner, BannerProgress progress);
}
