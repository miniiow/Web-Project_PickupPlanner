package pickup.banner;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.Params;

/** 배너 출현 목록 조회(F-60). GET /banner/detail.do. 파라미터: id(배너), 목록으로 돌아갈 때 쓰는 server */
public class BannerDetailController implements Controller {

	private final BannerService bannerService = new PickupBannerService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long id = Params.toLong(request.getParameter("id"));
		BannerDetailVO banner = (id == null) ? null : bannerService.getBannerDetail(id);
		if (banner == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return null;
		}
		request.setAttribute("banner", banner);
		request.setAttribute("backServer", Params.toLong(request.getParameter("server")));
		request.setAttribute("pageTitle", banner.getName());
		return "/WEB-INF/views/banner/detail.jsp";
	}
}
