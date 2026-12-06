package pickup.game.admin;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import pickup.common.web.Params;
import pickup.game.GameDao;
import pickup.game.GameOracleDao;
import pickup.game.GameVO;

/** 게임별 데이터를 다루는 화면의 게임 고르기. 요청 속성 games, game 을 넣는다. */
public final class GamePicker {

	private static final GameDao GAME_DAO = new GameOracleDao();

	private GamePicker() {
	}

	/** game 파라미터의 게임, 없으면 첫 게임. 등록된 게임이 없으면 null */
	public static GameVO pick(HttpServletRequest request) {
		List<GameVO> games = GAME_DAO.findActiveGames();
		Long id = Params.toLong(request.getParameter("game"));
		GameVO selected = games.isEmpty() ? null : games.get(0);
		for (GameVO game : games) {
			if (id != null && game.getId() == id) {
				selected = game;
			}
		}
		request.setAttribute("games", games);
		request.setAttribute("game", selected);
		return selected;
	}
}
