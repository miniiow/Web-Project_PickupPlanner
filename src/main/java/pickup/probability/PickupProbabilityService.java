package pickup.probability;

import java.util.HashSet;
import java.util.Set;

import pickup.banner.character.CharacterVO;
import pickup.gacha.PickupSimulatorService;
import pickup.gacha.SimBanner;
import pickup.gacha.SimulatorService;
import pickup.gacha.engine.GachaState;

/** {@link ProbabilityService} 의 기본 구현 */
public class PickupProbabilityService implements ProbabilityService {

	private final SimulatorService simulatorService = new PickupSimulatorService();

	@Override
	public Curve curve(SimBanner banner, Integer missCount, Integer pullCount, Set<Long> obtained, Set<Long> targets,
			int maxPulls) {
		if (!banner.isPullable()) {
			return Curve.fail("이 배너는 계산할 수 없습니다. " + banner.getProblem());
		}
		Set<Long> pickupIds = new HashSet<>();
		for (CharacterVO pickup : simulatorService.allPickups(banner)) {
			pickupIds.add(pickup.getId());
		}
		if (pickupIds.isEmpty()) {
			return Curve.fail("이 배너에는 픽업 캐릭터가 없어 계산할 수 없습니다.");
		}
		if (targets.isEmpty() || !pickupIds.containsAll(targets)) {
			return Curve.fail("목표 픽업 캐릭터를 1명 이상 골라 주세요.");
		}
		if (maxPulls < 0 || maxPulls > MAX_PULLS) {
			return Curve.fail("뽑을 수 있는 횟수는 0부터 " + MAX_PULLS + "까지의 정수로 입력해 주세요.");
		}
		// 시작 상태는 시뮬레이터(F-12)와 같은 방식으로 확인하고 만든다.
		GachaState state = new GachaState();
		String problem = simulatorService.applyStart(banner, state, missCount, pullCount, obtained);
		if (problem != null) {
			return Curve.fail(problem);
		}
		long bannerId = banner.getDetail().getId();
		ProbabilityCalculator calculator = new ProbabilityCalculator(banner.getRule(),
				banner.getDetail().getRarityGroups());
		return new Curve(null, calculator.cumulative(missCount, state.progress(bannerId), targets, maxPulls));
	}
}
