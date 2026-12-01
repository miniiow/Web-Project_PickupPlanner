package pickup.rule.admin;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;

/**
 * 확률·천장 규칙 등록·수정 처리(F-45). POST /admin/rule/save.do
 * 성공하면 수정 폼으로 돌아가고, 실패하면 입력값을 그대로 둔 채 이유를 보여 준다.
 */
public class AdminRuleSaveController implements Controller {

	/** 보장 줄은 최대 이만큼만 받는다 */
	private static final int MAX_GUARANTEE_LINES = 50;

	private final RuleService service = new PickupRuleService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long id = Params.toLong(request.getParameter("id"));
		Long gameId = Params.toLong(request.getParameter("game"));
		if (gameId == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return null;
		}

		RuleForm form = service.newForm(gameId);
		form.setId(id);
		form.setName(request.getParameter("name"));
		form.setDescription(request.getParameter("description"));
		form.setActive("Y".equals(request.getParameter("active")));
		form.setPityScope(request.getParameter("pityScope"));
		form.setPityGroupId(Params.toLong(request.getParameter("pityGroupId")));
		form.setNewGroupCode(request.getParameter("newGroupCode"));
		form.setNewGroupName(request.getParameter("newGroupName"));
		form.setPityRarityId(Params.toLong(request.getParameter("pityRarityId")));
		form.setPityStartCount(request.getParameter("pityStartCount"));
		form.setPityStepRate(request.getParameter("pityStepRate"));
		for (RuleForm.RateLine line : form.getRates()) {
			line.setBaseRate(request.getParameter("base_" + line.getRarityId()));
			line.setShareRate(request.getParameter("share_" + line.getRarityId()));
		}
		Integer count = Params.toInt(request.getParameter("gcount"));
		for (int i = 0; count != null && i < Math.min(count, MAX_GUARANTEE_LINES); i++) {
			if ("Y".equals(request.getParameter("g" + i + "_remove"))) {
				continue;
			}
			RuleForm.GuaranteeLine g = new RuleForm.GuaranteeLine();
			g.setKind(request.getParameter("g" + i + "_kind"));
			g.setTriggerCount(request.getParameter("g" + i + "_trigger"));
			g.setRarityId(Params.toLong(request.getParameter("g" + i + "_rarity")));
			g.setDistinct("Y".equals(request.getParameter("g" + i + "_distinct")));
			g.setDescription(request.getParameter("g" + i + "_desc"));
			form.getGuarantees().add(g);
		}

		RuleService.Result result = service.save(form);
		if (!result.ok()) {
			request.setAttribute("flash", result.message());
			request.setAttribute("flashError", true);
			return AdminRuleFormController.show(request, service, form);
		}
		AdminFlash.set(request, result.message(), false);
		return "redirect:/admin/rule/form.do?id=" + result.ruleId();
	}
}
