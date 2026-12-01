package pickup.gacha.process;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import pickup.gacha.SimBanner;
import pickup.gacha.SimulatorSession;
import pickup.gacha.engine.GachaState;

/** 뽑기 방식 고르기(F-13 자유 뽑기 / F-14 내 재화로 뽑기). POST /gacha/mode.do (banner, mode=FREE|WALLET) */
public class PullModeController extends SimulatorProcessController {

	@Override
	protected String process(HttpServletRequest request, SimBanner banner, GachaState state, HttpSession session) {
		SimulatorSession.setMode(session, request.getParameter("mode"));
		return null;
	}
}
