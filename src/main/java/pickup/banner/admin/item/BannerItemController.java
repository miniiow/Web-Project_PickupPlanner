package pickup.banner.admin.item;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.banner.admin.BannerAdminService;
import pickup.banner.admin.PickupBannerAdminService;
import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;

/**
 * 배너의 픽업(F-44)·출현 목록(F-61) 처리 컨트롤러의 공통 부분.
 * banner 파라미터를 확인해 change 를 부르고, 결과를 안내한 뒤 배너 수정 폼의 해당 칸으로 돌아간다.
 */
public abstract class BannerItemController implements Controller {

	protected final BannerAdminService adminService = new PickupBannerAdminService();

	@Override
	public final String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long bannerId = Params.toLong(request.getParameter("banner"));
		if (bannerId == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return null;
		}
		BannerAdminService.Result result = change(request, bannerId);
		if (result == null) {
			AdminFlash.set(request, "요청 값이 올바르지 않습니다.", true);
		} else {
			AdminFlash.set(request, result);
		}
		return "redirect:/admin/banner/form.do?id=" + bannerId + "#" + anchor();
	}

	/** 바꾸고 결과를 돌려준다. 요청 값이 잘못되었으면 null */
	protected abstract BannerAdminService.Result change(HttpServletRequest request, long bannerId);

	/** 돌아갈 화면 칸(pickups 또는 avail) */
	protected abstract String anchor();

	protected static Long characterId(HttpServletRequest request) {
		return Params.toLong(request.getParameter("character"));
	}

	protected static BigDecimal decimal(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return new BigDecimal(value.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}

	protected static List<Long> ids(String[] values) {
		List<Long> ids = new ArrayList<>();
		if (values != null) {
			for (String value : values) {
				Long id = Params.toLong(value);
				if (id != null) {
					ids.add(id);
				}
			}
		}
		return ids;
	}
}
