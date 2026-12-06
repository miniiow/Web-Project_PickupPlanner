package pickup.record;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.Params;
import pickup.member.security.Login;

/** 시뮬레이션 기록 목록(F-37). GET /record/list.do?page= */
public class RecordListController implements Controller {

	private final RecordService recordService = new PickupRecordService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		Integer page = Params.toInt(request.getParameter("page"));
		request.setAttribute("pageTitle", "뽑기 기록");
		request.setAttribute("result",
				recordService.getRecords(Login.member(request).getId(), page == null ? 1 : page));
		return "/WEB-INF/views/record/list.jsp";
	}
}
