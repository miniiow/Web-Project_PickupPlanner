package pickup.banner.admin;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.web.AdminFlash;
import pickup.common.web.Params;

/**
 * 배너 등록·수정(F-43)과 픽업(F-44), 출현 목록(F-61) 화면.
 * GET ?id=배너 (수정) 또는 ?game=게임 (새 배너), POST 저장
 */
@WebServlet("/admin/banners/edit")
public class AdminBannerEditServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final transient BannerAdminService adminService = new PickupBannerAdminService();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		Long id = Params.toLong(request.getParameter("id"));
		BannerForm form;
		if (id != null) {
			form = adminService.loadForm(id);
		} else {
			Long gameId = Params.toLong(request.getParameter("game"));
			form = gameId == null ? null : adminService.newForm(gameId);
		}
		if (form == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		AdminFlash.moveToRequest(request);
		show(request, response, form);
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		Long id = Params.toLong(request.getParameter("id"));
		Long gameId = Params.toLong(request.getParameter("game"));
		if (gameId == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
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
			// 입력값을 그대로 둔 채 이유를 보여 준다.
			request.setAttribute("flash", result.message());
			request.setAttribute("flashError", true);
			show(request, response, form);
			return;
		}
		AdminFlash.set(request, result);
		response.sendRedirect(request.getContextPath() + "/admin/banners/edit?id=" + result.bannerId());
	}

	private void show(HttpServletRequest request, HttpServletResponse response, BannerForm form)
			throws ServletException, IOException {
		long gameId = form.getGameId();
		request.setAttribute("form", form);
		request.setAttribute("types", adminService.getTypes(gameId));
		request.setAttribute("rules", adminService.getRules(gameId));
		request.setAttribute("statuses", BannerForm.STATUSES);
		request.setAttribute("pageTitle", form.isNew() ? "배너 등록" : "배너 수정");
		if (!form.isNew()) {
			long bannerId = form.getId();
			request.setAttribute("pickups", adminService.getPickups(bannerId));
			request.setAttribute("avail", adminService.getAvail(bannerId));
			request.setAttribute("copySources", adminService.getCopySources(gameId, bannerId));
			request.setAttribute("characterNames", adminService.getCharacterNames(gameId));
		}
		request.getRequestDispatcher("/WEB-INF/views/admin/banner-edit.jsp").forward(request, response);
	}
}
