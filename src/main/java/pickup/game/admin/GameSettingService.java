package pickup.game.admin;

import java.util.List;

import pickup.common.util.Option;
import pickup.game.admin.SettingRows.CostRow;
import pickup.game.admin.SettingRows.CurrencyRow;
import pickup.game.admin.SettingRows.ExchangeRow;
import pickup.game.admin.SettingRows.GameRow;
import pickup.game.admin.SettingRows.RarityRow;
import pickup.game.admin.SettingRows.ServerRow;
import pickup.game.admin.SettingRows.TypeRow;

/**
 * 게임 등록·수정(F-41)과 게임 설정(F-42: 서버, 등급, 재화, 환산 비율, 뽑기 비용, 배너 종류).
 * 값은 이 화면에서 데이터로만 바뀌고, 게임별 코드는 없다(C4).
 */
public interface GameSettingService {

	public record Result(boolean ok, String message, Long id) {
		static Result ok(String message) {
			return new Result(true, message, null);
		}

		static Result fail(String message) {
			return new Result(false, message, null);
		}
	}

	/** 요청 파라미터 읽기 */
	public interface Form {
		String get(String name);
	}

	List<GameRow> getGames();

	GameRow getGame(long gameId);

	List<ServerRow> getServers(long gameId);

	List<RarityRow> getRarities(long gameId);

	List<CurrencyRow> getCurrencies(long gameId);

	List<ExchangeRow> getExchanges(long gameId);

	List<CostRow> getCosts(long gameId);

	List<TypeRow> getTypes(long gameId);

	List<String> getPoolCodes(long gameId);

	List<Option> getRuleOptions(long gameId);

	/** 등급 설정이 맞는지 짧게 알려 준다(최고 등급은 하나). 문제 없으면 null */
	String checkRarities(long gameId);

	Result saveGame(Long id, Form f);

	/**
	 * @param section server, rarity, currency, exchange, cost, type
	 */
	Result saveSetting(long gameId, String section, Form f);

	/** 다른 데이터가 쓰고 있으면 지우지 않는다(관리자 기능 공통 규칙). */
	Result deleteSetting(long gameId, String section, Long id);
}
