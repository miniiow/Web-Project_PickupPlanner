package pickup.shop.admin;

import java.sql.SQLException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.db.DataAccessException;
import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.shop.ProductDao;
import pickup.shop.ProductOracleDao;

/** 판매 구간 지우기. POST /admin/product/delete.do (game, id). 확인은 화면에서 받는다. */
public class AdminProductDeleteController implements Controller {

	private final ProductDao productDao = new ProductOracleDao();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		Long gameId = Params.toLong(request.getParameter("game"));
		Long id = Params.toLong(request.getParameter("id"));
		if (gameId != null && id != null) {
			try {
				AdminFlash.set(request, productDao.deleteOrDisable(gameId, id) ? "판매 구간을 지웠습니다."
						: "저장한 계획에서 쓰고 있어 지우지 않고 사용 안 함으로 바꿨습니다.", false);
			} catch (SQLException e) {
				throw new DataAccessException("판매 구간 삭제 실패", e);
			}
		}
		return "redirect:/admin/product/list.do" + (gameId == null ? "" : "?game=" + gameId);
	}
}
