package pickup.banner.admin;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.web.AdminFlash;
import pickup.common.web.Params;

/**
 * 배너의 픽업(F-44)과 출현 목록(F-61) 바꾸기. 처리 후 배너 수정 화면으로 돌아간다.
 * 파라미터: banner, action
 * <ul>
 * <li>pickupAdd(name, weight, order), pickupUpdate(character, weight, order), pickupRemove(character)</li>
 * <li>availAdd(name), availRemove(character 여러 개), availClear, availCopy(from)</li>
 * </ul>
 */
@WebServlet("/admin/banners/items")
public class AdminBannerItemsServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final transient BannerAdminService adminService = new PickupBannerAdminService();

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long bannerId = Params.toLong(request.getParameter("banner"));
		if (bannerId == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}
		String action = request.getParameter("action");
		Long characterId = Params.toLong(request.getParameter("character"));
		String anchor = action != null && action.startsWith("avail") ? "#avail" : "#pickups";

		BannerAdminService.Result result = switch (action == null ? "" : action) {
			case "pickupAdd" -> adminService.addPickup(bannerId, request.getParameter("name"),
					decimal(request.getParameter("weight")), Params.toInt(request.getParameter("order")));
			case "pickupUpdate" -> characterId == null ? null
					: adminService.updatePickup(bannerId, characterId, decimal(request.getParameter("weight")),
							Params.toInt(request.getParameter("order")));
			case "pickupRemove" -> characterId == null ? null : adminService.removePickup(bannerId, characterId);
			case "availAdd" -> adminService.addAvail(bannerId, request.getParameter("name"));
			case "availRemove" -> adminService.removeAvail(bannerId, ids(request.getParameterValues("character")));
			case "availClear" -> adminService.clearAvail(bannerId);
			case "availCopy" -> adminService.copyAvail(bannerId, Params.toLong(request.getParameter("from")));
			default -> null;
		};
		if (result == null) {
			AdminFlash.set(request, "요청 값이 올바르지 않습니다.", true);
		} else {
			AdminFlash.set(request, result);
		}
		response.sendRedirect(request.getContextPath() + "/admin/banners/edit?id=" + bannerId + anchor);
	}

	private static BigDecimal decimal(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return new BigDecimal(value.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private static List<Long> ids(String[] values) {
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
