package pickup.gacha.process;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import pickup.gacha.SimBanner;
import pickup.gacha.SimulatorSession;
import pickup.gacha.engine.GachaState;

/** 처음부터: 이 배너의 진행을 지운다. POST /gacha/reset.do (banner) */
public class ResetController extends SimulatorProcessController {

	@Override
	protected boolean changesState() {
		return true;
	}

	@Override
	protected String process(HttpServletRequest request, SimBanner banner, GachaState state, HttpSession session) {
		long bannerId = banner.getDetail().getId();
		if (banner.getRule() != null) {
			synchronized (state) {
				state.resetBanner(banner.getRule(), bannerId);
			}
		}
		SimulatorSession.lastResults(session).remove(bannerId);
		return banner.getRule() != null && banner.getRule().isGroupScope()
				? "이 배너의 진행을 지웠습니다. 천장 횟수는 같은 묶음의 배너와 함께 쓰므로 그대로 둡니다."
				: "이 배너의 진행과 천장 횟수를 지웠습니다.";
	}
}
