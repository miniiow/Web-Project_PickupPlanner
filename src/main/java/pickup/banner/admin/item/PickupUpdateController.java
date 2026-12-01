package pickup.banner.admin.item;

import jakarta.servlet.http.HttpServletRequest;

import pickup.banner.admin.BannerAdminService;
import pickup.common.web.Params;

/** 픽업 비율·순서 수정(F-44). POST /admin/banner/pickupUpdate.do (banner, character, weight, order) */
public class PickupUpdateController extends BannerItemController {

	@Override
	protected BannerAdminService.Result change(HttpServletRequest request, long bannerId) {
		Long characterId = characterId(request);
		return characterId == null ? null
				: adminService.updatePickup(bannerId, characterId, decimal(request.getParameter("weight")),
						Params.toInt(request.getParameter("order")));
	}

	@Override
	protected String anchor() {
		return "pickups";
	}
}
