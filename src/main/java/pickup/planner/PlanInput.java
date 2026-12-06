package pickup.planner;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;

import pickup.common.web.Inputs;
import pickup.common.web.Params;
import pickup.common.web.Pick;

/**
 * 재화 플래너에 입력한 값. 계산(GET)·저장(POST)·불러오기가 같은 파라미터 이름을 쓴다.
 * <p>
 * cur_{재화}, basis=START|END, income·events·packages=Y, event·shownEvent·exEvent, pkg_{패키지}, prd_{구간},
 * miss, done, target(여러 개)
 */
public class PlanInput {

	public static final String BASIS_START = "START";
	public static final String BASIS_END = "END";

	private static final long COUNT_MAX = 9999;
	private static final long QUANTITY_MAX = 99;

	private final long gameId;
	private final long bannerId;
	private String basis = BASIS_START;
	private final Map<Long, Long> amounts = new LinkedHashMap<>();
	private boolean includeIncome = true;
	private boolean includeEvents = true;
	private boolean includePackages;
	private final Set<Long> excludedEvents = new LinkedHashSet<>();
	private final Map<Long, Integer> packageQuantities = new LinkedHashMap<>();
	private final Map<Long, Integer> productQuantities = new LinkedHashMap<>();
	private int missCount;
	private int pullCount;
	private final Set<Long> targets = new LinkedHashSet<>();
	private String problem;

	/** 처음 들어왔을 때의 값: 무과금(F-29), 정기 수입·이벤트 포함(F-26) */
	public PlanInput(long gameId, long bannerId) {
		this.gameId = gameId;
		this.bannerId = bannerId;
	}

	/** 계산·저장할 때 폼의 값을 읽는다. 잘못된 값이 있으면 getProblem 이 안내 문구를 돌려준다(Sec-005). */
	public static PlanInput read(HttpServletRequest request, long gameId, long bannerId) {
		PlanInput input = new PlanInput(gameId, bannerId);
		input.basis = BASIS_END.equals(request.getParameter("basis")) ? BASIS_END : BASIS_START;
		input.includeIncome = "Y".equals(request.getParameter("income"));
		input.includeEvents = "Y".equals(request.getParameter("events"));
		input.includePackages = "Y".equals(request.getParameter("packages"));

		for (String name : request.getParameterMap().keySet()) {
			String value = request.getParameter(name);
			if (name.startsWith("cur_")) {
				input.put(input.amounts, name.substring(4), value, Inputs.MAX_AMOUNT,
						"보유 재화는 0 이상의 숫자로 입력해 주세요.");
			} else if (name.startsWith("pkg_")) {
				input.putQuantity(input.packageQuantities, name.substring(4), value,
						"패키지 개수는 0 이상의 숫자로 입력해 주세요.");
			} else if (name.startsWith("prd_")) {
				input.putQuantity(input.productQuantities, name.substring(4), value,
						"오리지늄 구매 횟수는 0부터 " + QUANTITY_MAX + "까지의 정수로 입력해 주세요.");
			}
		}

		// 화면에 보였는데 체크를 푼 이벤트는 뺀다. 저장·불러오기는 뺀 이벤트를 exEvent 로 넘긴다.
		input.excludedEvents.addAll(Pick.ids(request, "exEvent"));
		Set<Long> checked = Pick.ids(request, "event");
		for (Long shown : Pick.ids(request, "shownEvent")) {
			if (checked.contains(shown)) {
				input.excludedEvents.remove(shown);
			} else {
				input.excludedEvents.add(shown);
			}
		}

		input.missCount = input.count(request.getParameter("miss"), "지금 천장 횟수를 확인해 주세요.");
		input.pullCount = input.count(request.getParameter("done"), "이미 뽑은 횟수를 확인해 주세요.");
		input.targets.addAll(Pick.ids(request, "target"));
		return input;
	}

	private int count(String value, String message) {
		if (Inputs.isBlank(value)) {
			return 0;
		}
		Long number = Params.toLong(value);
		if (number == null || number < 0 || number > COUNT_MAX) {
			problem = message;
			return 0;
		}
		return number.intValue();
	}

	private void put(Map<Long, Long> map, String id, String value, long max, String message) {
		if (Inputs.isBlank(value)) {
			return;
		}
		Long key = Params.toLong(id);
		Long number = Params.toLong(value);
		if (key == null || number == null || number < 0 || number > max) {
			problem = message;
		} else if (number > 0) {
			map.put(key, number);
		}
	}

	private void putQuantity(Map<Long, Integer> map, String id, String value, String message) {
		Map<Long, Long> one = new LinkedHashMap<>();
		put(one, id, value, QUANTITY_MAX, message);
		one.forEach((key, number) -> map.put(key, number.intValue()));
	}

	public long getGameId() {
		return gameId;
	}

	public long getBannerId() {
		return bannerId;
	}

	public String getBasis() {
		return basis;
	}

	public void setBasis(String basis) {
		this.basis = BASIS_END.equals(basis) ? BASIS_END : BASIS_START;
	}

	/** 재화 ID → 보유 수량 */
	public Map<Long, Long> getAmounts() {
		return amounts;
	}

	public boolean isIncludeIncome() {
		return includeIncome;
	}

	public void setIncludeIncome(boolean includeIncome) {
		this.includeIncome = includeIncome;
	}

	public boolean isIncludeEvents() {
		return includeEvents;
	}

	public void setIncludeEvents(boolean includeEvents) {
		this.includeEvents = includeEvents;
	}

	public boolean isIncludePackages() {
		return includePackages;
	}

	public void setIncludePackages(boolean includePackages) {
		this.includePackages = includePackages;
	}

	public Set<Long> getExcludedEvents() {
		return excludedEvents;
	}

	public Map<Long, Integer> getPackageQuantities() {
		return packageQuantities;
	}

	public Map<Long, Integer> getProductQuantities() {
		return productQuantities;
	}

	public int getMissCount() {
		return missCount;
	}

	public void setMissCount(int missCount) {
		this.missCount = missCount;
	}

	public int getPullCount() {
		return pullCount;
	}

	public void setPullCount(int pullCount) {
		this.pullCount = pullCount;
	}

	public Set<Long> getTargets() {
		return targets;
	}

	public String getProblem() {
		return problem;
	}

	/** 이 입력을 다시 읽을 수 있는 파라미터(이름 → 값들). 저장 폼의 hidden 과 불러오기 주소에 쓴다. */
	public Map<String, java.util.List<String>> getParameters() {
		Map<String, java.util.List<String>> map = new LinkedHashMap<>();
		add(map, "game", gameId);
		add(map, "banner", bannerId);
		add(map, "basis", basis);
		if (includeIncome) {
			add(map, "income", "Y");
		}
		if (includeEvents) {
			add(map, "events", "Y");
		}
		if (includePackages) {
			add(map, "packages", "Y");
		}
		amounts.forEach((id, amount) -> add(map, "cur_" + id, amount));
		packageQuantities.forEach((id, quantity) -> add(map, "pkg_" + id, quantity));
		productQuantities.forEach((id, quantity) -> add(map, "prd_" + id, quantity));
		excludedEvents.forEach(id -> add(map, "exEvent", id));
		add(map, "miss", missCount);
		add(map, "done", pullCount);
		targets.forEach(id -> add(map, "target", id));
		add(map, "calc", 1);
		return map;
	}

	private static void add(Map<String, java.util.List<String>> map, String name, Object value) {
		map.computeIfAbsent(name, key -> new java.util.ArrayList<>()).add(String.valueOf(value));
	}
}
