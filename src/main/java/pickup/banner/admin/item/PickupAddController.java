package pickup.banner.admin.item;

import jakarta.servlet.http.HttpServletRequest;

import pickup.banner.admin.BannerAdminService;
import pickup.common.web.Params;

/** 픽업 추가(F-44). POST /admin/banner/pickupAdd.do (banner, name, weight, order) */
public class PickupAddController extends BannerItemController {

	@Override
	protected BannerAdminService.Result change(HttpServletRequest request, long bannerId) {
		return adminService.addPickup(bannerId, request.getParameter("name"),
				decimal(request.getParameter("weight")), Params.toInt(request.getParameter("order")));
	}

	@Override
	protected String anchor() {
		return "pickups";
	}
}
