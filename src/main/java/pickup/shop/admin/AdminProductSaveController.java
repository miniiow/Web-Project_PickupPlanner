package pickup.shop.admin;

import java.sql.SQLException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.db.DataAccessException;
import pickup.common.db.Sql;
import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Inputs;
import pickup.common.web.Params;
import pickup.shop.ProductDao;
import pickup.shop.ProductOracleDao;
import pickup.shop.ProductVO;

/** 판매 구간 저장(F-49). POST /admin/product/save.do (game, id, name, currency, price, amount, active) */
public class AdminProductSaveController implements Controller {

	private final ProductDao productDao = new ProductOracleDao();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		Long gameId = Params.toLong(request.getParameter("game"));
		Long currencyId = Params.toLong(request.getParameter("currency"));
		String name = Params.trimToNull(request.getParameter("name"), 100);
		Long price = Inputs.amount(request.getParameter("price"));
		Long amount = Inputs.amount(request.getParameter("amount"));

		String problem = gameId == null || currencyId == null || name == null ? "이름과 재화를 입력해 주세요."
				: price == null || amount == null ? "금액과 수량은 0 이상의 숫자로 입력해 주세요." : null;
		if (problem == null) {
			try {
				productDao.save(new ProductVO(Params.toLong(request.getParameter("id")), gameId, currencyId, name,
						price, amount, "Y".equals(request.getParameter("active"))));
			} catch (SQLException e) {
				problem = Sql.constraintMessage(e);
				if (problem == null) {
					throw new DataAccessException("판매 구간 저장 실패", e);
				}
			}
		}
		AdminFlash.set(request, problem == null ? "판매 구간을 저장했습니다." : problem, problem != null);
		return "redirect:/admin/product/list.do" + (gameId == null ? "" : "?game=" + gameId);
	}
}
