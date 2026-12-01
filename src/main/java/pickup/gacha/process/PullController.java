package pickup.gacha.process;

import java.util.HashMap;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import pickup.gacha.SimBanner;
import pickup.gacha.SimulatorSession;
import pickup.gacha.engine.GachaState;
import pickup.gacha.engine.PullResult;
import pickup.gacha.engine.Wallet;
import pickup.game.CurrencySetup;

/**
 * 1회·10회 뽑기(F-08, F-09). POST /gacha/pull.do (banner, times=1|10)
 * 내 재화로 뽑기이면 재화를 먼저 낸다(F-14).
 */
public class PullController extends SimulatorProcessController {

	@Override
	protected String process(HttpServletRequest request, SimBanner banner, GachaState state, HttpSession session) {
		int times = "10".equals(request.getParameter("times")) ? 10 : 1;
		if (!banner.isPullable()) {
			return banner.getProblem();
		}
		if (SimulatorSession.MODE_WALLET.equals(SimulatorSession.mode(session))) {
			long gameId = banner.getDetail().getGameId();
			CurrencySetup setup = simulatorService.getCurrencySetup(gameId);
			HashMap<Long, Wallet> wallets = SimulatorSession.wallets(session);
			Wallet wallet = wallets.get(gameId);
			if (!setup.isUsable()) {
				return "이 게임은 뽑기 비용이 등록되지 않아 내 재화로 뽑을 수 없습니다.";
			}
			if (wallet == null) {
				return "먼저 보유 재화를 입력해 주세요.";
			}
			synchronized (wallet) {
				if (!wallet.pay(setup, times)) {
					return "재화가 부족합니다. 지금 재화로 " + wallet.countPulls(setup) + "회 뽑을 수 있습니다.";
				}
			}
			SimulatorSession.saveWallets(session, wallets);
		}
		List<PullResult> results = simulatorService.pull(banner, state, times);
		HashMap<Long, List<PullResult>> lastResults = SimulatorSession.lastResults(session);
		lastResults.put(banner.getDetail().getId(), results);
		SimulatorSession.saveLastResults(session, lastResults);
		return null;
	}
}
