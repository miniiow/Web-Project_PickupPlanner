package pickup.probability;

import java.util.Set;

import pickup.gacha.SimBanner;

/** 획득 확률(F-18)과 필요 횟수(F-19). 재화 플래너(F-31)도 같은 계산을 쓴다. */
public interface ProbabilityService {

	/** 계산하는 뽑기 횟수의 최대값 */
	int MAX_PULLS = 3000;

	/**
	 * problem 이 있으면 계산하지 않은 것이고, 없으면 cumulative[n] = n 번 안에 목표를 얻을 확률(0~1)
	 */
	public record Curve(String problem, double[] cumulative) {

		static Curve fail(String problem) {
			return new Curve(problem, null);
		}

		/** n 번 안에 얻을 확률(%) */
		public double percent(int pulls) {
			return cumulative[Math.max(0, Math.min(pulls, cumulative.length - 1))] * 100;
		}

		/** 확률이 goalPercent(%) 이상이 되는 최소 횟수. 계산 범위에서 못 닿으면 null */
		public Integer pullsFor(double goalPercent) {
			for (int n = 0; n < cumulative.length; n++) {
				if (cumulative[n] * 100 >= goalPercent) {
					return n;
				}
			}
			return null;
		}
	}

	/**
	 * @param missCount 지금 천장 횟수
	 * @param pullCount 이 배너에서 이미 뽑은 횟수
	 * @param obtained 이 배너에서 이미 얻은 픽업
	 * @param targets 목표 픽업(1명 이상, 하나라도 얻으면 성공)
	 * @param maxPulls 0 ~ MAX_PULLS
	 */
	Curve curve(SimBanner banner, Integer missCount, Integer pullCount, Set<Long> obtained, Set<Long> targets,
			int maxPulls);
}
