package pickup.event.admin;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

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
import pickup.game.GameVO;
import pickup.game.admin.GamePicker;

/** 이벤트 입력 폼(F-47). GET /admin/event/form.do?game=(새 이벤트) 또는 ?id= */
public class AdminEventFormController implements Controller {

	private static final String VIEW = "/WEB-INF/views/admin/event-edit.jsp";

	private final EventDao eventDao = new EventOracleDao();
	private final GameDao gameDao = new GameOracleDao();
	private final CurrencyDao currencyDao = new CurrencyOracleDao();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) throws IOException {
		Long id = Params.toLong(request.getParameter("id"));
		EventVO event = id == null ? null : eventDao.find(id);
		if (id != null && event == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return null;
		}
		GameVO game = GamePicker.pick(request);
		if (event != null) {
			for (Object g : (java.util.List<?>) request.getAttribute("games")) {
				if (((GameVO) g).getId() == event.getGameId()) {
					game = (GameVO) g;
				}
			}
			request.setAttribute("game", game);
		}
		if (game == null) {
			return "redirect:/admin/event/list.do";
		}
		AdminFlash.moveToRequest(request);
		return show(request, game.getId(), event, null);
	}

	/** 저장에 실패했을 때도 쓴다. 그때는 JSP 가 입력한 값(param)을 다시 보여 준다. */
	String show(HttpServletRequest request, long gameId, EventVO event, String error) {
		request.setAttribute("pageTitle", event == null ? "이벤트 추가" : "이벤트 수정");
		request.setAttribute("event", event);
		request.setAttribute("formError", error);
		request.setAttribute("servers", gameDao.findServers(gameId));
		request.setAttribute("currencies", currencyDao.findSetup(gameId).getCurrencies());
		return VIEW;
	}
}
