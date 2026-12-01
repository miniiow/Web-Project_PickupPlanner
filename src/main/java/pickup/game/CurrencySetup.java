package pickup.game;

import java.util.ArrayList;
import java.util.List;

/** 게임의 재화 종류, 환산 비율(currency_exchange), 뽑기 1회 비용(pull_cost) */
public class CurrencySetup {

	/** from 재화 fromAmount 개를 to 재화 toAmount 개로 바꾼다. */
	public record Exchange(long fromId, long toId, long fromAmount, long toAmount) {
	}

	/** 이 재화 costPerPull 개로 1회 뽑는다. */
	public record PullCost(long currencyId, long costPerPull) {
	}

	private final List<CurrencyVO> currencies = new ArrayList<>();
	private final List<Exchange> exchanges = new ArrayList<>();
	private final List<PullCost> pullCosts = new ArrayList<>();

	/** 화면에 보일 순서(sort_order) */
	public List<CurrencyVO> getCurrencies() {
		return currencies;
	}

	public List<Exchange> getExchanges() {
		return exchanges;
	}

	/** 쓰는 순서: 1회 비용이 작은 재화(헤드헌팅권 같은 뽑기 전용 재화)부터 */
	public List<PullCost> getPullCosts() {
		return pullCosts;
	}

	public boolean isUsable() {
		return !pullCosts.isEmpty();
	}
}
