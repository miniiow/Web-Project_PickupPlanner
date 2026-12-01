package pickup.banner.admin.item;

import jakarta.servlet.http.HttpServletRequest;

import pickup.banner.admin.BannerAdminService;

/** 출현 목록 모두 지우기(F-61). 지우면 배너 종류의 기본 출현 풀을 쓴다. POST /admin/banner/availClear.do (banner) */
public class AvailClearController extends BannerItemController {

	@Override
	protected BannerAdminService.Result change(HttpServletRequest request, long bannerId) {
		return adminService.clearAvail(bannerId);
	}

	@Override
	protected String anchor() {
		return "avail";
	}
}
