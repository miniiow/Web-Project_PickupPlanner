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
import pickup.event.EventVO;
import pickup.event.admin.AmountInput;
import pickup.event.admin.ScheduleInput;
import pickup.game.CurrencyDao;
import pickup.game.CurrencyOracleDao;
import pickup.game.GameDao;
import pickup.game.GameOracleDao;
import pickup.game.ServerVO;
import pickup.game.admin.GamePicker;
import pickup.shop.PackageDao;
import pickup.shop.PackageOracleDao;
import pickup.shop.PackageVO;

/**
 * 패키지 저장(F-48). POST /admin/package/save.do
 * (game, id, name, kind, price, limit, status, event, start_/end_/confirmed_{서버}, amount_{재화})
 */
public class AdminPackageSaveController implements Controller {

	private final PackageDao packageDao = new PackageOracleDao();
	private final GameDao gameDao = new GameOracleDao();
	private final CurrencyDao currencyDao = new CurrencyOracleDao();
	private final AdminPackageFormController form = new AdminPackageFormController();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws Exception {
		Long gameId = Params.toLong(request.getParameter("game"));
		if (gameId == null) {
			return "redirect:/admin/package/list.do";
		}
		Long id = Params.toLong(request.getParameter("id"));
		String name = Params.trimToNull(request.getParameter("name"), 200);
		String kind = request.getParameter("kind");
		String status = request.getParameter("status");
		Long price = Inputs.amount(request.getParameter("price"));
		String rawLimit = request.getParameter("limit");
		Long limit = Inputs.amount(rawLimit);
		boolean permanent = PackageVO.PERMANENT.equals(kind);
		java.util.List<ServerVO> servers = gameDao.findServers(gameId);
		ScheduleInput.Result schedules = ScheduleInput.read(request, servers, !permanent);
		AmountInput.Result items = AmountInput.read(request, currencyDao.findSetup(gameId).getCurrencies());
		boolean baseSchedule = servers.stream()
				.anyMatch(s -> s.isBase() && schedules.schedules().containsKey(s.getId()));

		String problem = null;
		if (name == null) {
			problem = "패키지 이름을 입력해 주세요.";
		} else if (!permanent && !PackageVO.LIMITED.equals(kind)) {
			problem = "구분을 골라 주세요.";
		} else if (!EventVO.ACTIVE.equals(status) && !EventVO.PENDING.equals(status)
				&& !EventVO.INACTIVE.equals(status)) {
			problem = "상태를 골라 주세요.";
		} else if (price == null) {
			problem = "금액은 0 이상의 숫자로 입력해 주세요.";
		} else if (!Inputs.isBlank(rawLimit) && (limit == null || limit == 0)) {
			problem = "구매 제한은 1 이상의 숫자로 입력하거나 비워 두세요.";
		} else if (schedules.problem() != null) {
			problem = schedules.problem();
		} else if (!baseSchedule) {
			problem = "기준 서버의 판매 기간을 입력해 주세요.";
		} else if (items.problem() != null) {
			problem = items.problem();
		} else if (items.amounts().isEmpty()) {
			problem = "구성 재화를 하나 이상 입력해 주세요.";
		}
		if (problem == null) {
			try {
				long saved = packageDao.save(new PackageVO(id, gameId, Params.toLong(request.getParameter("event")),
						name, kind, price, Inputs.isBlank(rawLimit) ? null : limit.intValue(), status,
						schedules.schedules(), items.amounts()));
				AdminFlash.set(request, "패키지를 저장했습니다.", false);
				return "redirect:/admin/package/form.do?id=" + saved;
			} catch (SQLException e) {
				problem = Sql.constraintMessage(e);
				if (problem == null) {
					throw new DataAccessException("패키지 저장 실패", e);
				}
			}
		}
		GamePicker.pick(request);
		return form.show(request, gameId, id == null ? null : packageDao.find(id), problem);
	}
}
