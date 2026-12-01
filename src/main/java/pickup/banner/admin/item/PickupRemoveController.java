package pickup.banner.admin.item;

import jakarta.servlet.http.HttpServletRequest;

import pickup.banner.admin.BannerAdminService;

/** 픽업 빼기(F-44). POST /admin/banner/pickupRemove.do (banner, character) */
public class PickupRemoveController extends BannerItemController {

	@Override
	protected BannerAdminService.Result change(HttpServletRequest request, long bannerId) {
		Long characterId = characterId(request);
		return characterId == null ? null : adminService.removePickup(bannerId, characterId);
	}

	@Override
	protected String anchor() {
		return "pickups";
	}
}
