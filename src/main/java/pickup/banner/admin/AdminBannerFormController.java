package pickup.banner.admin;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;

/**
 * 배너 등록·수정 폼(F-43)과 픽업(F-44), 출현 목록(F-61) 화면.
 * GET /admin/banner/form.do?id=배너 (수정) 또는 ?game=게임 (새 배너). 저장은 /admin/banner/save.do
 */
public class AdminBannerFormController implements Controller {

	private final BannerAdminService adminService = new PickupBannerAdminService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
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
			return null;
		}
		AdminFlash.moveToRequest(request);
		return show(request, adminService, form);
	}

	/** 폼 화면에 보일 값을 넣고 JSP 경로를 돌려준다. 저장에 실패했을 때 입력값을 그대로 보일 때도 쓴다. */
	static String show(HttpServletRequest request, BannerAdminService adminService, BannerForm form) {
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
		return "/WEB-INF/views/admin/banner-edit.jsp";
	}
}
