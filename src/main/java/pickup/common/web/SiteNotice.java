package pickup.common.web;

import jakarta.servlet.http.HttpServletRequest;

/** 다음 화면 머리말에 한 번만 보이는 안내(header.jspf) */
public final class SiteNotice {

	private SiteNotice() {
	}

	public static void set(HttpServletRequest request, String message) {
		request.getSession().setAttribute("siteNotice", message);
	}
}
