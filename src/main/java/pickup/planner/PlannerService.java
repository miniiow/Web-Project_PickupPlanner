package pickup.planner;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import pickup.banner.BannerOptionVO;
import pickup.event.EventVO;
import pickup.event.ScheduleVO;
import pickup.game.CurrencySetup;
import pickup.game.CurrencyVO;
import pickup.shop.PackageVO;
import pickup.shop.ProductVO;

/** 재화 플래너 계산(F-20~F-31) */
public interface PlannerService {

	/** 계산 기간(오늘~목표 날짜). days 는 목표 날짜가 지났으면 0 */
	public record Period(LocalDate today, LocalDate target, long days, boolean past) {
	}

	public record EventItem(EventVO event, ScheduleVO schedule) {
	}

	public record PackageItem(PackageVO pack, ScheduleVO schedule) {
	}

	/** 계산 기간에 고를 수 있는 항목 */
	public record Choices(Period period, List<EventItem> events, List<PackageItem> packages, List<ProductVO> products,
			boolean hasIncome) {
	}

	/** 재화 하나의 출처별 합 */
	public record Line(CurrencyVO currency, String imagePath, long owned, long income, long event, long pack,
			long product) {

		public long free() {
			return owned + income + event;
		}

		public long total() {
			return free() + pack + product;
		}
	}

	/** 뽑기 환산 결과. remains 는 뽑고 남는 재화(재화 ID → 수량), percent 는 목표를 정했을 때만 있다. */
	public record Outcome(int pulls, Map<Long, Long> remains, String percent) {
	}

	/**
	 * @param paid 패키지·오리지늄을 고르지 않았으면 null (F-30)
	 * @param unconvertible 뽑기로 바꿀 수 없는데 수량이 있는 재화 이름
	 * @param price 고른 상품의 금액 합(원)
	 */
	public record Result(List<Line> lines, Outcome free, Outcome paid, List<String> unconvertible, long price,
			boolean convertible, boolean hasExpected) {

		public int increase() {
			return paid == null ? 0 : paid.pulls() - free.pulls();
		}
	}

	/** problem 이 있으면 result 는 null */
	public record Calculation(String problem, Result result) {
	}

	CurrencySetup getCurrencySetup(long gameId);

	Choices getChoices(PlanInput input, BannerOptionVO banner);

	Calculation calculate(PlanInput input, Choices choices);
}
