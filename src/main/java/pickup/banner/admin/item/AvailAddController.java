package pickup.banner.admin.item;

import jakarta.servlet.http.HttpServletRequest;

import pickup.banner.admin.BannerAdminService;

/** 출현 목록에 캐릭터 넣기(F-61). POST /admin/banner/availAdd.do (banner, name) */
public class AvailAddController extends BannerItemController {

	@Override
	protected BannerAdminService.Result change(HttpServletRequest request, long bannerId) {
		return adminService.addAvail(bannerId, request.getParameter("name"));
	}

	@Override
	protected String anchor() {
		return "avail";
	}
}
