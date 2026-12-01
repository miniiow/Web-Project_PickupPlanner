package pickup.rule.admin;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;

/**
 * 확률·천장 규칙 등록·수정 폼(F-45). GET /admin/rule/form.do?id=규칙 (수정) 또는 ?game=게임 (새 규칙)
 * 저장은 /admin/rule/save.do, 지우기는 /admin/rule/delete.do
 */
public class AdminRuleFormController implements Controller {

	private final RuleService service = new PickupRuleService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long id = Params.toLong(request.getParameter("id"));
		Long gameId = Params.toLong(request.getParameter("game"));
		RuleForm form = id != null ? service.loadForm(id) : (gameId != null ? service.newForm(gameId) : null);
		if (form == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return null;
		}
		AdminFlash.moveToRequest(request);
		return show(request, service, form);
	}

	/** 폼 화면에 보일 값을 넣고 JSP 경로를 돌려준다. 저장에 실패했을 때 입력값을 그대로 보일 때도 쓴다. */
	static String show(HttpServletRequest request, RuleService service, RuleForm form) {
		service.addEmptyGuaranteeLines(form);
		request.setAttribute("form", form);
		request.setAttribute("rarities", service.getRarities(form.getGameId()));
		request.setAttribute("groups", service.getPityGroups(form.getGameId()));
		request.setAttribute("kinds", service.getKinds());
		request.setAttribute("pageTitle", form.isNew() ? "규칙 등록" : "규칙 수정");
		return "/WEB-INF/views/admin/rule-edit.jsp";
	}
}
