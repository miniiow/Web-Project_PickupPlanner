package pickup.shop.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.game.CurrencyDao;
import pickup.game.CurrencyOracleDao;
import pickup.game.GameVO;
import pickup.game.admin.GamePicker;
import pickup.shop.ProductDao;
import pickup.shop.ProductOracleDao;

/** 오리지늄 판매 구간(F-49). GET /admin/product/list.do?game= */
public class AdminProductListController implements Controller {

	private final ProductDao productDao = new ProductOracleDao();
	private final CurrencyDao currencyDao = new CurrencyOracleDao();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		GameVO game = GamePicker.pick(request);
		if (game != null) {
			request.setAttribute("currencies", currencyDao.findSetup(game.getId()).getCurrencies());
			request.setAttribute("products", productDao.findByGame(game.getId()));
		}
		request.setAttribute("pageTitle", "오리지늄 판매 구간 관리");
		AdminFlash.moveToRequest(request);
		return "/WEB-INF/views/admin/products.jsp";
	}
}
