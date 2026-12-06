package pickup.shop.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.game.GameDao;
import pickup.game.GameOracleDao;
import pickup.game.GameVO;
import pickup.game.admin.GamePicker;
import pickup.shop.PackageDao;
import pickup.shop.PackageOracleDao;

/** 패키지 목록(F-48). GET /admin/package/list.do?game= */
public class AdminPackageListController implements Controller {

	private final PackageDao packageDao = new PackageOracleDao();
	private final GameDao gameDao = new GameOracleDao();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		GameVO game = GamePicker.pick(request);
		if (game != null) {
			request.setAttribute("packages", packageDao.findByGame(game.getId()));
			request.setAttribute("servers", gameDao.findServers(game.getId()));
		}
		request.setAttribute("pageTitle", "패키지 관리");
		AdminFlash.moveToRequest(request);
		return "/WEB-INF/views/admin/package-list.jsp";
	}
}
