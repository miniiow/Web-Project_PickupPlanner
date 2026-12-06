package pickup.event.admin;

import java.sql.SQLException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.db.DataAccessException;
import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.event.EventDao;
import pickup.event.EventOracleDao;

/** 이벤트 지우기. POST /admin/event/delete.do (game, id). 확인은 화면에서 받는다. */
public class AdminEventDeleteController implements Controller {

	private final EventDao eventDao = new EventOracleDao();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		Long gameId = Params.toLong(request.getParameter("game"));
		Long id = Params.toLong(request.getParameter("id"));
		if (id != null) {
			try {
				AdminFlash.set(request, eventDao.deleteOrDisable(id) ? "이벤트를 지웠습니다."
						: "저장한 계획이나 패키지에서 쓰고 있어 지우지 않고 사용 안 함으로 바꿨습니다.", false);
			} catch (SQLException e) {
				throw new DataAccessException("이벤트 삭제 실패", e);
			}
		}
		return "redirect:/admin/event/list.do" + (gameId == null ? "" : "?game=" + gameId);
	}
}
