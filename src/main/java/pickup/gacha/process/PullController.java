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
import pickup.member.security.Login;
import pickup.record.RecordDraft;
import pickup.wallet.PickupWalletService;
import pickup.wallet.WalletService;

/**
 * 1회·10회 뽑기(F-08, F-09). POST /gacha/pull.do (banner, times=1|10)
 * 내 재화로 뽑기이면 재화를 먼저 낸다(F-14).
 */
public class PullController extends SimulatorProcessController {

	private final WalletService walletService = new PickupWalletService();

	@Override
	protected boolean changesState() {
		return true;
	}

	@Override
	protected String process(HttpServletRequest request, SimBanner banner, GachaState state, HttpSession session) {
		int times = "10".equals(request.getParameter("times")) ? 10 : 1;
		if (!banner.isPullable()) {
			return banner.getProblem();
		}
		boolean ownCurrency = SimulatorSession.MODE_WALLET.equals(SimulatorSession.mode(session));
		if (ownCurrency) {
			long gameId = banner.getDetail().getGameId();
			CurrencySetup setup = simulatorService.getCurrencySetup(gameId);
			Wallet wallet = SimulatorSession.wallets(session).get(gameId);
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
			// 줄어드는 것은 시뮬레이터의 재화뿐이다. 확률 계산용 재화(CALC)는 그대로 둔다.
			walletService.put(session, Login.member(request), WalletService.SIM, gameId, wallet);
		}
		long bannerId = banner.getDetail().getId();
		int startMiss = state.getMissCount(banner.getRule(), bannerId);
		int startPulls = state.progress(bannerId).getPullCount();
		List<PullResult> results = simulatorService.pull(banner, state, times);
		request.setAttribute(RECORD, new RecordDraft(banner.getDetail().getGameId(), bannerId, startMiss, startPulls,
				ownCurrency ? RecordDraft.MODE_OWN : RecordDraft.MODE_FREE, results));
		HashMap<Long, List<PullResult>> lastResults = SimulatorSession.lastResults(session);
		lastResults.put(bannerId, results);
		SimulatorSession.saveLastResults(session, lastResults);
		return null;
	}
}
