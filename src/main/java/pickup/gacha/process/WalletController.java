package pickup.gacha.process;

import java.util.HashMap;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import pickup.common.web.Params;
import pickup.gacha.SimBanner;
import pickup.gacha.SimulatorSession;
import pickup.gacha.engine.GachaState;
import pickup.gacha.engine.Wallet;
import pickup.game.CurrencySetup;
import pickup.game.CurrencyVO;

/** 보유 재화 입력(F-14). POST /gacha/wallet.do (banner, cur_재화ID). 0 이상의 정수만 받는다(Sec-005). */
public class WalletController extends SimulatorProcessController {

	/** 재화 입력의 최대값(Sec-005) */
	private static final long MAX_AMOUNT = 1_000_000_000L;

	@Override
	protected String process(HttpServletRequest request, SimBanner banner, GachaState state, HttpSession session) {
		long gameId = banner.getDetail().getGameId();
		CurrencySetup setup = simulatorService.getCurrencySetup(gameId);
		Wallet wallet = new Wallet();
		for (CurrencyVO currency : setup.getCurrencies()) {
			String raw = request.getParameter("cur_" + currency.getId());
			if (raw == null || raw.isBlank()) {
				wallet.setBalance(currency.getId(), 0); // 입력하지 않은 재화는 0
				continue;
			}
			Long amount = Params.toLong(raw.replace(",", ""));
			if (amount == null || amount < 0 || amount > MAX_AMOUNT) {
				return currency.getName() + " 수량은 0부터 " + MAX_AMOUNT + "까지의 정수로 입력해 주세요.";
			}
			wallet.setBalance(currency.getId(), amount);
		}
		HashMap<Long, Wallet> wallets = SimulatorSession.wallets(session);
		wallets.put(gameId, wallet);
		SimulatorSession.saveWallets(session, wallets);
		SimulatorSession.setMode(session, SimulatorSession.MODE_WALLET);
		return "보유 재화를 저장했습니다.";
	}
}
