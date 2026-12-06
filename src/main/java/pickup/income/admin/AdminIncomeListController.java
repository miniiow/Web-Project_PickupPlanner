package pickup.income.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.game.CurrencyDao;
import pickup.game.CurrencyOracleDao;
import pickup.game.GameVO;
import pickup.game.admin.GamePicker;
import pickup.income.IncomeDao;
import pickup.income.IncomeOracleDao;

/** 정기 수입 목록·입력(F-46). GET /admin/income/list.do?game= */
public class AdminIncomeListController implements Controller {

	private final IncomeDao incomeDao = new IncomeOracleDao();
	private final CurrencyDao currencyDao = new CurrencyOracleDao();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		GameVO game = GamePicker.pick(request);
		if (game != null) {
			request.setAttribute("currencies", currencyDao.findSetup(game.getId()).getCurrencies());
			request.setAttribute("incomes", incomeDao.findByGame(game.getId()));
		}
		request.setAttribute("pageTitle", "정기 수입 관리");
		AdminFlash.moveToRequest(request);
		return "/WEB-INF/views/admin/incomes.jsp";
	}
}
