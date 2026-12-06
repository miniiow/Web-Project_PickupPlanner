package pickup.gacha.process;

import java.util.HashSet;
import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import pickup.common.web.Params;
import pickup.gacha.SimBanner;
import pickup.gacha.SimulatorSession;
import pickup.gacha.engine.GachaState;

/** 시작 상태 설정(F-12). POST /gacha/start.do (banner, miss, pulls, obtained 여러 개) */
public class StartStateController extends SimulatorProcessController {

	@Override
	protected boolean changesState() {
		return true;
	}

	@Override
	protected String process(HttpServletRequest request, SimBanner banner, GachaState state, HttpSession session) {
		Set<Long> obtained = new HashSet<>();
		String[] values = request.getParameterValues("obtained");
		if (values != null) {
			for (String value : values) {
				Long id = Params.toLong(value);
				if (id == null) {
					return "얻은 픽업 캐릭터 값이 올바르지 않습니다.";
				}
				obtained.add(id);
			}
		}
		String problem = simulatorService.applyStart(banner, state,
				Params.toInt(request.getParameter("miss")), Params.toInt(request.getParameter("pulls")), obtained);
		if (problem != null) {
			return problem;
		}
		SimulatorSession.lastResults(session).remove(banner.getDetail().getId());
		return "시작 상태를 적용했습니다.";
	}
}
