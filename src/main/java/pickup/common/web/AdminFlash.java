package pickup.common.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import pickup.banner.admin.BannerAdminService;

/** POST 처리 결과를 다음 화면 한 번만 보여 준다. */
public final class AdminFlash {

	private static final String MESSAGE = "adminFlash";
	private static final String ERROR = "adminFlashError";

	private AdminFlash() {
	}

	public static void set(HttpServletRequest request, BannerAdminService.Result result) {
		set(request, result.message(), !result.ok());
	}

	public static void set(HttpServletRequest request, String message, boolean error) {
		HttpSession session = request.getSession();
		session.setAttribute(MESSAGE, message);
		session.setAttribute(ERROR, error);
	}

	public static void moveToRequest(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session == null) {
			return;
		}
		request.setAttribute("flash", session.getAttribute(MESSAGE));
		request.setAttribute("flashError", session.getAttribute(ERROR));
		session.removeAttribute(MESSAGE);
		session.removeAttribute(ERROR);
	}
}
