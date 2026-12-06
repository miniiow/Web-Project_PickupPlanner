package pickup.event.admin;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

import pickup.common.web.Inputs;
import pickup.game.CurrencyVO;

/** 재화별 수량 입력(amount_{재화}) 읽기. 비었거나 0 이면 넣지 않는다. */
public final class AmountInput {

	/** problem 이 null 이면 amounts 를 쓸 수 있다. */
	public record Result(String problem, Map<Long, Long> amounts) {
	}

	private AmountInput() {
	}

	public static Result read(HttpServletRequest request, List<CurrencyVO> currencies) {
		Map<Long, Long> amounts = new LinkedHashMap<>();
		for (CurrencyVO currency : currencies) {
			String raw = request.getParameter("amount_" + currency.getId());
			if (Inputs.isBlank(raw)) {
				continue;
			}
			Long amount = Inputs.amount(raw);
			if (amount == null) {
				return new Result(currency.getName() + " 수량은 0 이상의 숫자로 입력해 주세요.", amounts);
			}
			if (amount > 0) {
				amounts.put(currency.getId(), amount);
			}
		}
		return new Result(null, amounts);
	}
}
