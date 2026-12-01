package pickup.banner.admin;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;

/**
 * 배너 등록·수정 처리(F-43). POST /admin/banner/save.do
 * 성공하면 수정 폼으로 돌아가고, 실패하면 입력값을 그대로 둔 채 이유를 보여 준다.
 */
public class AdminBannerSaveController implements Controller {

	private final BannerAdminService adminService = new PickupBannerAdminService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long id = Params.toLong(request.getParameter("id"));
		Long gameId = Params.toLong(request.getParameter("game"));
		if (gameId == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return null;
		}
		BannerForm form = adminService.newForm(gameId);
		form.setId(id);
		form.setTypeId(Params.toLong(request.getParameter("typeId")));
		form.setRuleId(Params.toLong(request.getParameter("ruleId")));
		form.setName(request.getParameter("name"));
		form.setNote(request.getParameter("note"));
		form.setStatus(request.getParameter("status"));
		for (ScheduleForm s : form.getSchedules()) {
			String prefix = "s" + s.getServerId() + "_";
			s.setStart(request.getParameter(prefix + "start"));
			s.setEnd(request.getParameter(prefix + "end"));
			s.setExternalId(request.getParameter(prefix + "external"));
			s.setConfirmed("Y".equals(request.getParameter(prefix + "confirmed")));
		}

		BannerAdminService.Result result = adminService.saveBanner(form);
		if (!result.ok()) {
			request.setAttribute("flash", result.message());
			request.setAttribute("flashError", true);
			return AdminBannerFormController.show(request, adminService, form);
		}
		AdminFlash.set(request, result);
		return "redirect:/admin/banner/form.do?id=" + result.bannerId();
	}
}
