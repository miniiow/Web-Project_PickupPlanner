package pickup.record;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.Params;
import pickup.common.web.SiteNotice;
import pickup.member.security.Login;

/** 시뮬레이션 기록 삭제(F-58). POST /record/deleteProcess.do (id). 확인은 화면에서 받는다. */
public class RecordDeleteController implements Controller {

	private final RecordService recordService = new PickupRecordService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		Long id = Params.toLong(request.getParameter("id"));
		boolean deleted = id != null && recordService.delete(Login.member(request).getId(), id);
		SiteNotice.set(request, deleted ? "기록을 삭제했습니다. 통계에서도 빠집니다." : "없거나 접근할 수 없는 기록입니다.");
		return "redirect:/record/list.do";
	}
}
