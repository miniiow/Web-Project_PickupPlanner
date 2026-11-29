package pickup.banner;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.web.Params;

/** 배너 출현 목록 조회(F-60). 파라미터: id(배너), 목록으로 돌아갈 때 쓰는 server */
@WebServlet("/banners/detail")
public class BannerDetailServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final transient BannerService bannerService = new PickupBannerService();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		Long id = Params.toLong(request.getParameter("id"));
		BannerDetail banner = (id == null) ? null : bannerService.getBannerDetail(id);
		if (banner == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		request.setAttribute("banner", banner);
		request.setAttribute("backServer", Params.toLong(request.getParameter("server")));
		request.setAttribute("pageTitle", banner.getName());
		request.getRequestDispatcher("/WEB-INF/views/banner/detail.jsp").forward(request, response);
	}
}
