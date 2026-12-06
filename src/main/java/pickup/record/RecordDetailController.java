package pickup.record;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.Params;
import pickup.member.security.Login;

/** 시뮬레이션 기록 상세(F-38). GET /record/detail.do?id= */
public class RecordDetailController implements Controller {

	private final RecordService recordService = new PickupRecordService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long id = Params.toLong(request.getParameter("id"));
		RecordDao.RecordRow record = id == null ? null : recordService.getRecord(Login.member(request).getId(), id);
		request.setAttribute("pageTitle", "뽑기 기록 상세");
		if (record == null) {
			// 다른 회원의 기록과 없는 기록을 구별해 알려 주지 않는다.
			response.setStatus(HttpServletResponse.SC_NOT_FOUND);
		} else {
			request.setAttribute("record", record);
			request.setAttribute("results", recordService.getResults(record.id()));
		}
		return "/WEB-INF/views/record/detail.jsp";
	}
}
