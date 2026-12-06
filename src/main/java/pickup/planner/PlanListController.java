package pickup.planner;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.member.security.Login;

/** 저장한 재화 계획 목록(F-33). GET /planner/list.do */
public class PlanListController implements Controller {

	private final PlanDao planDao = new PlanOracleDao();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		request.setAttribute("pageTitle", "저장한 재화 계획");
		request.setAttribute("plans", planDao.findByMember(Login.member(request).getId()));
		return "/WEB-INF/views/planner/list.jsp";
	}
}
