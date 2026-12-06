package pickup.income.admin;

import java.sql.SQLException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.db.DataAccessException;
import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.income.IncomeDao;
import pickup.income.IncomeOracleDao;

/** 정기 수입 지우기. POST /admin/income/delete.do (game, id). 저장한 계획은 항목을 가리키지 않아 바로 지운다. */
public class AdminIncomeDeleteController implements Controller {

	private final IncomeDao incomeDao = new IncomeOracleDao();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		Long gameId = Params.toLong(request.getParameter("game"));
		Long id = Params.toLong(request.getParameter("id"));
		if (gameId != null && id != null) {
			try {
				incomeDao.delete(gameId, id);
				AdminFlash.set(request, "정기 수입을 지웠습니다.", false);
			} catch (SQLException e) {
				throw new DataAccessException("정기 수입 삭제 실패", e);
			}
		}
		return "redirect:/admin/income/list.do" + (gameId == null ? "" : "?game=" + gameId);
	}
}
