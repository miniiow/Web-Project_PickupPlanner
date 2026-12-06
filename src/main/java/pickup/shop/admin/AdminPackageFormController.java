package pickup.shop.admin;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.event.EventDao;
import pickup.event.EventOracleDao;
import pickup.game.CurrencyDao;
import pickup.game.CurrencyOracleDao;
import pickup.game.GameDao;
import pickup.game.GameOracleDao;
import pickup.game.GameVO;
import pickup.game.admin.GamePicker;
import pickup.shop.PackageDao;
import pickup.shop.PackageOracleDao;
import pickup.shop.PackageVO;

/** 패키지 입력 폼(F-48). GET /admin/package/form.do?game=(새 패키지) 또는 ?id= */
public class AdminPackageFormController implements Controller {

	private static final String VIEW = "/WEB-INF/views/admin/package-edit.jsp";

	private final PackageDao packageDao = new PackageOracleDao();
	private final EventDao eventDao = new EventOracleDao();
	private final GameDao gameDao = new GameOracleDao();
	private final CurrencyDao currencyDao = new CurrencyOracleDao();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long id = Params.toLong(request.getParameter("id"));
		PackageVO pack = id == null ? null : packageDao.find(id);
		if (id != null && pack == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return null;
		}
		GameVO game = GamePicker.pick(request);
		if (pack != null) {
			for (Object g : (List<?>) request.getAttribute("games")) {
				if (((GameVO) g).getId() == pack.getGameId()) {
					game = (GameVO) g;
				}
			}
			request.setAttribute("game", game);
		}
		if (game == null) {
			return "redirect:/admin/package/list.do";
		}
		AdminFlash.moveToRequest(request);
		return show(request, game.getId(), pack, null);
	}

	/** 저장에 실패했을 때도 쓴다. 그때는 JSP 가 입력한 값(param)을 다시 보여 준다. */
	String show(HttpServletRequest request, long gameId, PackageVO pack, String error) {
		request.setAttribute("pageTitle", pack == null ? "패키지 추가" : "패키지 수정");
		request.setAttribute("pkg", pack);
		request.setAttribute("formError", error);
		request.setAttribute("servers", gameDao.findServers(gameId));
		request.setAttribute("currencies", currencyDao.findSetup(gameId).getCurrencies());
		request.setAttribute("events", eventDao.findByGame(gameId));
		return VIEW;
	}
}
