package pickup.event.admin;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.event.EventDao;
import pickup.event.EventOracleDao;
import pickup.event.EventVO;
import pickup.game.GameDao;
import pickup.game.GameOracleDao;
import pickup.game.GameVO;
import pickup.game.admin.GamePicker;

/** 이벤트 목록(F-47). GET /admin/event/list.do?game=&status= */
public class AdminEventListController implements Controller {

	private final EventDao eventDao = new EventOracleDao();
	private final GameDao gameDao = new GameOracleDao();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		GameVO game = GamePicker.pick(request);
		if (game != null) {
			String status = Params.trimToNull(request.getParameter("status"), 10);
			List<EventVO> events = eventDao.findByGame(game.getId()).stream()
					.filter(e -> status == null || status.equals(e.getStatus())).toList();
			request.setAttribute("events", events);
			request.setAttribute("status", status);
			request.setAttribute("servers", gameDao.findServers(game.getId()));
		}
		request.setAttribute("pageTitle", "이벤트 관리");
		AdminFlash.moveToRequest(request);
		return "/WEB-INF/views/admin/event-list.jsp";
	}
}
