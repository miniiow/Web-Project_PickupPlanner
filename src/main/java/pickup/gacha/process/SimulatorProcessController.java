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
import pickup.gacha.save.MemberGachaService;
import pickup.gacha.save.PickupMemberGachaService;
import pickup.member.MemberVO;
import pickup.member.security.Csrf;
import pickup.member.security.Login;
import pickup.record.RecordDraft;

/**
 * 시뮬레이터 처리 컨트롤러의 공통 부분. 배너(banner 파라미터)를 불러와 process 를 부르고,
 * 안내 문구를 세션에 둔 뒤 시뮬레이터 화면(/gacha/simulator.do)으로 돌려보낸다(POST 후 GET).
 * 회원은 저장해 둔 상태를 불러와 처리하고 다시 저장한다(F-16, F-36). 저장되는 값을 바꾸므로 CSRF 토큰도 확인한다.
 */
public abstract class SimulatorProcessController implements Controller {

	/** 저장할 뽑기 기록을 process 가 넣어 두는 요청 속성 */
	protected static final String RECORD = "recordDraft";

	protected final SimulatorService simulatorService = new PickupSimulatorService();
	private final MemberGachaService memberGachaService = new PickupMemberGachaService();

	@Override
	public final String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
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
		GachaState state = SimulatorSession.state(session);

		String message;
		synchronized (state) {
			if (member != null) {
				memberGachaService.load(member.getId(), banner, state);
			}
			message = process(request, banner, state, session);
			if (member != null && changesState() && !memberGachaService.save(member.getId(), banner, state,
					(RecordDraft) request.getAttribute(RECORD))) {
				message = "저장하지 못했습니다. 이번 뽑기 결과는 화면에만 보이고 기록과 천장 상태에는 남지 않습니다.";
			}
		}
		SimulatorSession.setFlash(session, message);
		SimulatorSession.saveState(session, state);
		return "redirect:/gacha/simulator.do?banner=" + bannerId;
	}

	/** 천장 상태나 진행을 바꾸는 처리이면 true. 회원은 처리 뒤에 저장한다. */
	protected boolean changesState() {
		return false;
	}

	/** 처리하고 다음 화면에 보일 안내 문구를 돌려준다(없으면 null). */
	protected abstract String process(HttpServletRequest request, SimBanner banner, GachaState state, HttpSession session);
}
