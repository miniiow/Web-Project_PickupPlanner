package pickup.gacha.engine;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

import pickup.game.CurrencySetup;

/**
 * 사용자가 입력한 보유 재화(F-14). 뽑기 비용과 환산 비율은 게임 데이터를 따른다.
 * <p>
 * 1회 뽑을 때는 뽑기 비용이 있는 재화를 1회 비용이 작은 것부터 쓴다(명일방주: 헤드헌팅권 → 합성옥).
 * 그 재화가 모자라면 그 재화로 바꿀 수 있는 재화를 필요한 만큼만 바꾼다(10회 헤드헌팅권 → 헤드헌팅권, 오리지늄 → 합성옥).
 */
public class Wallet implements Serializable {

	private static final long serialVersionUID = 1L;
	private static final int COUNT_LIMIT = 100_000;

	private final LinkedHashMap<Long, Long> balances = new LinkedHashMap<>();

	public Map<Long, Long> getBalances() {
		return balances;
	}

	public long balance(long currencyId) {
		return balances.getOrDefault(currencyId, 0L);
	}

	public void setBalance(long currencyId, long amount) {
		balances.put(currencyId, Math.max(0, amount));
	}

	public Wallet copy() {
		Wallet copy = new Wallet();
		copy.balances.putAll(balances);
		return copy;
	}

	/** 지금 재화로 뽑을 수 있는 횟수 */
	public int countPulls(CurrencySetup setup) {
		Wallet copy = copy();
		int count = 0;
		while (count < COUNT_LIMIT && copy.payOne(setup)) {
			count++;
		}
		return count;
	}

	/** times 회분을 낼 수 있으면 내고 true, 모자라면 아무것도 바꾸지 않고 false */
	public boolean pay(CurrencySetup setup, int times) {
		Wallet copy = copy();
		for (int i = 0; i < times; i++) {
			if (!copy.payOne(setup)) {
				return false;
			}
		}
		balances.clear();
		balances.putAll(copy.balances);
		return true;
	}

	private boolean payOne(CurrencySetup setup) {
		for (CurrencySetup.PullCost cost : setup.getPullCosts()) {
			long id = cost.currencyId();
			if (balance(id) < cost.costPerPull()) {
				fillFromExchanges(setup, id, cost.costPerPull() - balance(id));
			}
			if (balance(id) >= cost.costPerPull()) {
				setBalance(id, balance(id) - cost.costPerPull());
				return true;
			}
		}
		return false;
	}

	/** target 재화가 shortage 만큼 모자랄 때, 바꿀 수 있는 재화를 필요한 만큼만 바꾼다. */
	private void fillFromExchanges(CurrencySetup setup, long target, long shortage) {
		for (CurrencySetup.Exchange ex : setup.getExchanges()) {
			if (ex.toId() != target || shortage <= 0) {
				continue;
			}
			long units = (shortage + ex.toAmount() - 1) / ex.toAmount();
			long need = units * ex.fromAmount();
			if (balance(ex.fromId()) >= need) {
				setBalance(ex.fromId(), balance(ex.fromId()) - need);
				setBalance(target, balance(target) + units * ex.toAmount());
				return;
			}
		}
	}
}
