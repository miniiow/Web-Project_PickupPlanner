package pickup.rule.admin;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;

/**
 * 규칙 지우기(F-45). POST /admin/rule/delete.do (id, game)
 * 쓰는 배너·배너 종류가 있으면 거절하고 수정 폼으로 돌아간다.
 */
public class AdminRuleDeleteController implements Controller {

	private final RuleService service = new PickupRuleService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long id = Params.toLong(request.getParameter("id"));
		Long gameId = Params.toLong(request.getParameter("game"));
		if (id == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return null;
		}
		RuleService.Result result = service.delete(id);
		AdminFlash.set(request, result.message(), !result.ok());
		if (!result.ok()) {
			return "redirect:/admin/rule/form.do?id=" + id;
		}
		return "redirect:/admin/rule/list.do" + (gameId == null ? "" : "?game=" + gameId);
	}
}
