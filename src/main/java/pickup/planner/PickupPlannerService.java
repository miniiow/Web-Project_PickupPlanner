package pickup.planner;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import pickup.banner.BannerOptionVO;
import pickup.common.db.Sql;
import pickup.event.EventDao;
import pickup.event.EventOracleDao;
import pickup.event.EventVO;
import pickup.event.ScheduleVO;
import pickup.gacha.PickupSimulatorService;
import pickup.gacha.SimBanner;
import pickup.gacha.SimulatorService;
import pickup.gacha.engine.Wallet;
import pickup.game.CurrencyDao;
import pickup.game.CurrencyOracleDao;
import pickup.game.CurrencySetup;
import pickup.game.CurrencyVO;
import pickup.game.GameDao;
import pickup.game.GameOracleDao;
import pickup.game.ServerVO;
import pickup.income.IncomeDao;
import pickup.income.IncomeOracleDao;
import pickup.income.IncomeVO;
import pickup.probability.PickupProbabilityService;
import pickup.probability.ProbabilityFormController;
import pickup.probability.ProbabilityService;
import pickup.shop.PackageDao;
import pickup.shop.PackageOracleDao;
import pickup.shop.PackageVO;
import pickup.shop.ProductDao;
import pickup.shop.ProductOracleDao;
import pickup.shop.ProductVO;

/** {@link PlannerService} 의 기본 구현. 일정은 기준 서버(한국) 일정을 쓴다(Plan-006). */
public class PickupPlannerService implements PlannerService {

	private final GameDao gameDao = new GameOracleDao();
	private final CurrencyDao currencyDao = new CurrencyOracleDao();
	private final IncomeDao incomeDao = new IncomeOracleDao();
	private final EventDao eventDao = new EventOracleDao();
	private final PackageDao packageDao = new PackageOracleDao();
	private final ProductDao productDao = new ProductOracleDao();
	private final SimulatorService simulatorService = new PickupSimulatorService();
	private final ProbabilityService probabilityService = new PickupProbabilityService();

	@Override
	public CurrencySetup getCurrencySetup(long gameId) {
		return currencyDao.findSetup(gameId);
	}

	@Override
	public Choices getChoices(PlanInput input, BannerOptionVO banner) {
		LocalDate today = LocalDate.now();
		LocalDate target = (PlanInput.BASIS_END.equals(input.getBasis()) ? banner.getEndAt() : banner.getStartAt())
				.toLocalDate();
		boolean past = target.isBefore(today);
		Period period = new Period(today, target, past ? 0 : ChronoUnit.DAYS.between(today, target), past);

		long gameId = input.getGameId();
		long baseServer = gameDao.findServers(gameId).stream().filter(ServerVO::isBase).mapToLong(ServerVO::getId)
				.findFirst().orElse(-1);

		// 목표 날짜 안에 끝나는 이벤트만(F-23)
		List<EventItem> events = new ArrayList<>();
		for (EventVO event : eventDao.findByGame(gameId)) {
			ScheduleVO schedule = event.getSchedules().get(baseServer);
			if (!past && EventVO.ACTIVE.equals(event.getStatus()) && schedule != null) {
				LocalDate end = schedule.getEndAt().toLocalDate();
				if (!end.isBefore(today) && !end.isAfter(target)) {
					events.add(new EventItem(event, schedule));
				}
			}
		}
		events.sort(Comparator.comparing((EventItem e) -> e.schedule().getStartAt()));

		// 계산 기간에 판매 기간이 걸치는 패키지(F-27)
		List<PackageItem> packages = new ArrayList<>();
		for (PackageVO pack : packageDao.findByGame(gameId)) {
			ScheduleVO schedule = pack.getSchedules().get(baseServer);
			if (!past && EventVO.ACTIVE.equals(pack.getStatus()) && schedule != null
					&& !schedule.getStartAt().toLocalDate().isAfter(target)
					&& (schedule.getEndAt() == null || !schedule.getEndAt().toLocalDate().isBefore(today))) {
				packages.add(new PackageItem(pack, schedule));
			}
		}
		packages.sort(Comparator.comparing((PackageItem p) -> p.pack().getKind())
				.thenComparing(p -> p.schedule().getStartAt()));

		List<ProductVO> products = productDao.findByGame(gameId).stream().filter(ProductVO::isActive).toList();
		boolean hasIncome = incomeDao.findByGame(gameId).stream().anyMatch(IncomeVO::isActive);
		return new Choices(period, events, packages, products, hasIncome);
	}

	@Override
	public Calculation calculate(PlanInput input, Choices choices) {
		if (input.getProblem() != null) {
			return fail(input.getProblem());
		}
		long gameId = input.getGameId();
		CurrencySetup setup = currencyDao.findSetup(gameId);

		Map<Long, Long> income = new HashMap<>();
		if (input.isIncludeIncome() && !choices.period().past()) {
			for (IncomeVO v : incomeDao.findByGame(gameId)) {
				if (v.isActive()) {
					add(income, v.getCurrencyId(), v.getAmount() * times(v, choices.period()));
				}
			}
		}

		Map<Long, Long> events = new HashMap<>();
		boolean expected = false;
		if (input.isIncludeEvents()) {
			for (EventItem item : choices.events()) {
				if (!input.getExcludedEvents().contains(item.event().getId())) {
					item.event().getRewards().forEach((currency, amount) -> add(events, currency, amount));
					expected |= !item.schedule().isConfirmed();
				}
			}
		}

		long price = 0;
		boolean bought = false;
		Map<Long, Long> packs = new HashMap<>();
		if (input.isIncludePackages()) {
			for (PackageItem item : choices.packages()) {
				PackageVO pack = item.pack();
				int quantity = input.getPackageQuantities().getOrDefault(pack.getId(), 0);
				if (quantity == 0) {
					continue;
				}
				if (pack.getPurchaseLimit() != null && quantity > pack.getPurchaseLimit()) {
					return fail("'" + pack.getName() + "'은(는) " + pack.getPurchaseLimit() + "개까지만 살 수 있습니다.");
				}
				pack.getItems().forEach((currency, amount) -> add(packs, currency, amount * quantity));
				price += pack.getPrice() * quantity;
				expected |= !item.schedule().isConfirmed();
				bought = true;
			}
		}

		Map<Long, Long> products = new HashMap<>();
		for (ProductVO product : choices.products()) {
			int quantity = input.getProductQuantities().getOrDefault(product.getId(), 0);
			if (quantity > 0) {
				add(products, product.getCurrencyId(), product.getAmount() * quantity);
				price += product.getPrice() * quantity;
				bought = true;
			}
		}

		Map<Long, String> images = new HashMap<>();
		Sql.query("SELECT currency_id, image_path FROM currency WHERE game_id = ?",
				rs -> images.put(rs.getLong(1), rs.getString(2)), gameId);

		List<Line> lines = new ArrayList<>();
		Wallet free = new Wallet();
		Wallet paid = new Wallet();
		List<String> unconvertible = new ArrayList<>();
		Set<Long> usable = usableCurrencies(setup);
		for (CurrencyVO c : setup.getCurrencies()) {
			Line line = new Line(c, images.get(c.getId()), input.getAmounts().getOrDefault(c.getId(), 0L),
					income.getOrDefault(c.getId(), 0L), events.getOrDefault(c.getId(), 0L),
					packs.getOrDefault(c.getId(), 0L), products.getOrDefault(c.getId(), 0L));
			lines.add(line);
			free.setBalance(c.getId(), line.free());
			paid.setBalance(c.getId(), line.total());
			if (line.total() > 0 && !usable.contains(c.getId())) {
				unconvertible.add(c.getName());
			}
		}

		int freePulls = setup.isUsable() ? free.countPulls(setup) : 0;
		int paidPulls = setup.isUsable() ? paid.countPulls(setup) : 0;

		// 목표 픽업을 골랐으면 그 횟수 안에 얻을 확률(F-31)
		String freePercent = null;
		String paidPercent = null;
		if (!input.getTargets().isEmpty()) {
			SimBanner banner = simulatorService.loadBanner(input.getBannerId());
			if (banner == null || !banner.isPullable()) {
				return fail("이 배너는 규칙이 없어 확률을 계산할 수 없습니다. 목표 선택을 풀고 다시 계산해 주세요.");
			}
			int max = Math.min(Math.max(freePulls, bought ? paidPulls : 0), ProbabilityService.MAX_PULLS);
			ProbabilityService.Curve curve = probabilityService.curve(banner, input.getMissCount(),
					input.getPullCount(), Set.of(), input.getTargets(), max);
			if (curve.problem() != null) {
				return fail(curve.problem());
			}
			freePercent = ProbabilityFormController.percentText(curve.percent(freePulls));
			paidPercent = ProbabilityFormController.percentText(curve.percent(paidPulls));
		}

		Outcome freeOutcome = new Outcome(freePulls, remains(free, setup, freePulls), freePercent);
		Outcome paidOutcome = bought ? new Outcome(paidPulls, remains(paid, setup, paidPulls), paidPercent) : null;
		return new Calculation(null, new Result(lines, freeOutcome, paidOutcome, unconvertible, price,
				setup.isUsable(), expected));
	}

	/**
	 * 계산 기간(내일~목표 날짜)에 정기 수입이 들어오는 횟수. 매일은 날마다, 매주는 월요일, 매월은 1일에 받는 것으로 센다.
	 */
	static long times(IncomeVO income, Period period) {
		LocalDate from = period.today().plusDays(1);
		if (income.getStartDate().isAfter(from)) {
			from = income.getStartDate();
		}
		LocalDate to = period.target();
		if (income.getEndDate() != null && income.getEndDate().isBefore(to)) {
			to = income.getEndDate();
		}
		if (from.isAfter(to)) {
			return 0;
		}
		return switch (income.getPeriodType()) {
			case IncomeVO.DAILY -> ChronoUnit.DAYS.between(from, to) + 1;
			case IncomeVO.WEEKLY -> {
				LocalDate monday = from.with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
				yield monday.isAfter(to) ? 0 : ChronoUnit.WEEKS.between(monday, to) + 1;
			}
			default -> {
				LocalDate first = from.getDayOfMonth() == 1 ? from : from.with(TemporalAdjusters.firstDayOfNextMonth());
				yield first.isAfter(to) ? 0 : ChronoUnit.MONTHS.between(first, to) + 1;
			}
		};
	}

	/** 뽑기 비용에 쓰이거나 그 재화로 바꿀 수 있는 재화 */
	private static Set<Long> usableCurrencies(CurrencySetup setup) {
		Set<Long> costs = new HashSet<>();
		setup.getPullCosts().forEach(c -> costs.add(c.currencyId()));
		Set<Long> usable = new HashSet<>(costs);
		for (CurrencySetup.Exchange ex : setup.getExchanges()) {
			if (costs.contains(ex.toId())) {
				usable.add(ex.fromId());
			}
		}
		return usable;
	}

	private static Map<Long, Long> remains(Wallet wallet, CurrencySetup setup, int pulls) {
		Wallet copy = wallet.copy();
		copy.pay(setup, pulls);
		return new LinkedHashMap<>(copy.getBalances());
	}

	private static void add(Map<Long, Long> map, long key, long amount) {
		map.merge(key, amount, Long::sum);
	}

	private static Calculation fail(String problem) {
		return new Calculation(problem, null);
	}
}
