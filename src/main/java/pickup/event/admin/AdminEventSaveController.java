package pickup.event.admin;

import java.sql.SQLException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.db.DataAccessException;
import pickup.common.db.Sql;
import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.event.EventDao;
import pickup.event.EventOracleDao;
import pickup.event.EventVO;
import pickup.game.CurrencyDao;
import pickup.game.CurrencyOracleDao;
import pickup.game.GameDao;
import pickup.game.GameOracleDao;
import pickup.game.admin.GamePicker;

/**
 * 이벤트·보상 저장(F-47). POST /admin/event/save.do
 * (game, id, name, status, start_/end_/confirmed_{서버}, amount_{재화})
 */
public class AdminEventSaveController implements Controller {

	private final EventDao eventDao = new EventOracleDao();
	private final GameDao gameDao = new GameOracleDao();
	private final CurrencyDao currencyDao = new CurrencyOracleDao();
	private final AdminEventFormController form = new AdminEventFormController();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws Exception {
		Long gameId = Params.toLong(request.getParameter("game"));
		if (gameId == null) {
			return "redirect:/admin/event/list.do";
		}
		Long id = Params.toLong(request.getParameter("id"));
		String name = Params.trimToNull(request.getParameter("name"), 200);
		String status = request.getParameter("status");
		ScheduleInput.Result schedules = ScheduleInput.read(request, gameDao.findServers(gameId), true);
		AmountInput.Result rewards = AmountInput.read(request, currencyDao.findSetup(gameId).getCurrencies());

		String problem = name == null ? "이벤트 이름을 입력해 주세요."
				: !EventVO.ACTIVE.equals(status) && !EventVO.PENDING.equals(status) && !EventVO.INACTIVE.equals(status)
						? "상태를 골라 주세요."
						: schedules.problem() != null ? schedules.problem()
								: schedules.schedules().isEmpty() ? "서버 하나 이상의 일정을 입력해 주세요." : rewards.problem();
		if (problem == null) {
			try {
				long saved = eventDao.save(
						new EventVO(id, gameId, name, status, schedules.schedules(), rewards.amounts()));
				AdminFlash.set(request, "이벤트를 저장했습니다.", false);
				return "redirect:/admin/event/form.do?id=" + saved;
			} catch (SQLException e) {
				problem = Sql.constraintMessage(e);
				if (problem == null) {
					throw new DataAccessException("이벤트 저장 실패", e);
				}
			}
		}
		GamePicker.pick(request);
		return form.show(request, gameId, id == null ? null : eventDao.find(id), problem);
	}
}
