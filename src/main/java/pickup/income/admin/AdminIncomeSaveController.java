package pickup.income.admin;

import java.sql.SQLException;
import java.time.LocalDate;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.db.DataAccessException;
import pickup.common.db.Sql;
import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Inputs;
import pickup.common.web.Params;
import pickup.income.IncomeDao;
import pickup.income.IncomeOracleDao;
import pickup.income.IncomeVO;

/** 정기 수입 저장(F-46). POST /admin/income/save.do (game, id, currency, name, amount, period, start, end, active) */
public class AdminIncomeSaveController implements Controller {

	private final IncomeDao incomeDao = new IncomeOracleDao();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		Long gameId = Params.toLong(request.getParameter("game"));
		Long currencyId = Params.toLong(request.getParameter("currency"));
		String name = Params.trimToNull(request.getParameter("name"), 100);
		Long amount = Inputs.amount(request.getParameter("amount"));
		String period = request.getParameter("period");
		LocalDate start = Inputs.date(request.getParameter("start"));
		String rawEnd = request.getParameter("end");
		LocalDate end = Inputs.date(rawEnd);

		String problem = null;
		if (gameId == null || currencyId == null || name == null) {
			problem = "이름과 재화를 입력해 주세요.";
		} else if (amount == null) {
			problem = "수량은 0 이상의 숫자로 입력해 주세요.";
		} else if (!IncomeVO.DAILY.equals(period) && !IncomeVO.WEEKLY.equals(period)
				&& !IncomeVO.MONTHLY.equals(period)) {
			problem = "주기를 골라 주세요.";
		} else if (start == null || (!Inputs.isBlank(rawEnd) && end == null)) {
			problem = "적용 기간의 날짜를 확인해 주세요.";
		} else if (end != null && end.isBefore(start)) {
			problem = "적용 시작일이 종료일보다 늦습니다.";
		}
		if (problem == null) {
			try {
				incomeDao.save(new IncomeVO(Params.toLong(request.getParameter("id")), gameId, currencyId, name, amount,
						period, start, end, "Y".equals(request.getParameter("active"))));
			} catch (SQLException e) {
				problem = Sql.constraintMessage(e);
				if (problem == null) {
					throw new DataAccessException("정기 수입 저장 실패", e);
				}
			}
		}
		AdminFlash.set(request, problem == null ? "정기 수입을 저장했습니다." : problem, problem != null);
		return "redirect:/admin/income/list.do" + (gameId == null ? "" : "?game=" + gameId);
	}
}
