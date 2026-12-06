package pickup.gacha.process;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import pickup.gacha.SimBanner;
import pickup.gacha.SimulatorSession;
import pickup.gacha.engine.GachaState;
import pickup.member.security.Login;
import pickup.wallet.PickupWalletService;
import pickup.wallet.WalletService;

/** 시뮬레이터 보유 재화 입력(F-14). POST /gacha/wallet.do (banner, cur_재화ID). 회원은 DB 에도 저장한다. */
public class WalletController extends SimulatorProcessController {

	private final WalletService walletService = new PickupWalletService();

	@Override
	protected String process(HttpServletRequest request, SimBanner banner, GachaState state, HttpSession session) {
		long gameId = banner.getDetail().getGameId();
		WalletService.Parsed parsed = walletService.read(request, simulatorService.getCurrencySetup(gameId));
		if (parsed.problem() != null) {
			return parsed.problem();
		}
		boolean saved = walletService.put(session, Login.member(request), WalletService.SIM, gameId, parsed.wallet());
		SimulatorSession.setMode(session, SimulatorSession.MODE_WALLET);
		return saved ? "보유 재화를 저장했습니다." : "보유 재화를 계정에 저장하지 못했습니다. 로그아웃하면 사라집니다.";
	}
}
