package pickup.banner.admin.item;

import jakarta.servlet.http.HttpServletRequest;

import pickup.banner.admin.BannerAdminService;
import pickup.common.web.Params;

/** 다른 배너의 출현 목록 복사해 오기(F-61). POST /admin/banner/availCopy.do (banner, from) */
public class AvailCopyController extends BannerItemController {

	@Override
	protected BannerAdminService.Result change(HttpServletRequest request, long bannerId) {
		return adminService.copyAvail(bannerId, Params.toLong(request.getParameter("from")));
	}

	@Override
	protected String anchor() {
		return "avail";
	}
}
