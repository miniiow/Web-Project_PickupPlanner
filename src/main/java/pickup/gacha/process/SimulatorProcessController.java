package pickup.gacha.process;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import pickup.common.framework.Controller;
import pickup.common.web.Params;
import pickup.gacha.PickupSimulatorService;
import pickup.gacha.SimBanner;
import pickup.gacha.SimulatorService;
import pickup.gacha.SimulatorSession;
import pickup.gacha.engine.GachaState;

/**
 * 시뮬레이터 처리 컨트롤러의 공통 부분. 배너(banner 파라미터)를 불러와 process 를 부르고,
 * 안내 문구를 세션에 둔 뒤 시뮬레이터 화면(/gacha/simulator.do)으로 돌려보낸다(POST 후 GET).
 */
public abstract class SimulatorProcessController implements Controller {

	protected final SimulatorService simulatorService = new PickupSimulatorService();

	@Override
	public final String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long bannerId = Params.toLong(request.getParameter("banner"));
		SimBanner banner = bannerId == null ? null : simulatorService.loadBanner(bannerId);
		if (banner == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return null;
		}
		HttpSession session = request.getSession();
		GachaState state = SimulatorSession.state(session);

		SimulatorSession.setFlash(session, process(request, banner, state, session));
		SimulatorSession.saveState(session, state);
		return "redirect:/gacha/simulator.do?banner=" + bannerId;
	}

	/** 처리하고 다음 화면에 보일 안내 문구를 돌려준다(없으면 null). */
	protected abstract String process(HttpServletRequest request, SimBanner banner, GachaState state, HttpSession session);
}
