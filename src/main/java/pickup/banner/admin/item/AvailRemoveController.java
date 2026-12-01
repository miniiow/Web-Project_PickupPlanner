package pickup.banner.admin.item;

import jakarta.servlet.http.HttpServletRequest;

import pickup.banner.admin.BannerAdminService;

/** 출현 목록에서 고른 캐릭터 빼기(F-61). POST /admin/banner/availRemove.do (banner, character 여러 개) */
public class AvailRemoveController extends BannerItemController {

	@Override
	protected BannerAdminService.Result change(HttpServletRequest request, long bannerId) {
		return adminService.removeAvail(bannerId, ids(request.getParameterValues("character")));
	}

	@Override
	protected String anchor() {
		return "avail";
	}
}
