package pickup.record;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.util.Option;
import pickup.common.web.Params;
import pickup.member.security.Login;

/** 최고 등급 평균 횟수(F-39), 설정 확률과 실제 결과 비교(F-40). GET /record/stats.do?type=배너 종류 ID */
public class StatsController implements Controller {

	private final RecordService recordService = new PickupRecordService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		long memberId = Login.member(request).getId();
		List<Option> types = recordService.getRecordedTypes(memberId);
		request.setAttribute("pageTitle", "뽑기 통계");
		request.setAttribute("types", types);
		if (!types.isEmpty()) {
			Long type = Params.toLong(request.getParameter("type"));
			long selected = types.get(0).getId();
			for (Option option : types) {
				if (type != null && option.getId() == type) {
					selected = type;
				}
			}
			request.setAttribute("selectedType", selected);
			request.setAttribute("stats", recordService.getStats(memberId, selected));
			request.setAttribute("fewHits", RecordService.FEW_HITS);
			request.setAttribute("fewPulls", RecordService.FEW_PULLS);
		}
		return "/WEB-INF/views/record/stats.jsp";
	}
}
