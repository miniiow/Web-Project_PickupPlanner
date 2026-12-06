package pickup.probability;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.common.framework.Controller;
import pickup.common.web.Params;
import pickup.gacha.PickupSimulatorService;
import pickup.gacha.SimBanner;
import pickup.gacha.SimulatorService;
import pickup.member.MemberVO;
import pickup.member.security.Csrf;
import pickup.member.security.Login;
import pickup.wallet.PickupWalletService;
import pickup.wallet.WalletService;

/** 확률 계산에 쓸 보유 재화 저장. POST /probability/wallet.do (banner, cur_재화ID). 회원은 DB 에도 저장한다. */
public class ProbabilityWalletController implements Controller {

	private final SimulatorService simulatorService = new PickupSimulatorService();
	private final WalletService walletService = new PickupWalletService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long bannerId = Params.toLong(request.getParameter("banner"));
		SimBanner banner = bannerId == null ? null : simulatorService.loadBanner(bannerId);
		if (banner == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return null;
		}
		MemberVO member = Login.member(request);
		if (member != null && !Csrf.isValid(request)) {
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return null;
		}
		HttpSession session = request.getSession();
		long gameId = banner.getDetail().getGameId();
		WalletService.Parsed parsed = walletService.read(request, simulatorService.getCurrencySetup(gameId));
		String message = parsed.problem();
		if (message == null) {
			message = walletService.put(session, member, WalletService.CALC, gameId, parsed.wallet())
					? "보유 재화를 저장했습니다."
					: "보유 재화를 계정에 저장하지 못했습니다. 로그아웃하면 사라집니다.";
		}
		session.setAttribute(ProbabilityFormController.FLASH, message);
		return "redirect:/probability/form.do?banner=" + bannerId;
	}
}
