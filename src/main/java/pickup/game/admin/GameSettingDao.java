package pickup.game.admin;

import java.sql.SQLException;
import java.util.List;

import pickup.game.admin.SettingRows.CostRow;
import pickup.game.admin.SettingRows.CurrencyRow;
import pickup.game.admin.SettingRows.ExchangeRow;
import pickup.game.admin.SettingRows.GameRow;
import pickup.game.admin.SettingRows.PityGroupRow;
import pickup.game.admin.SettingRows.RarityRow;
import pickup.game.admin.SettingRows.ServerRow;
import pickup.game.admin.SettingRows.TypeRow;

/**
 * 게임과 게임 설정(F-41, F-42): game, server, rarity, currency, currency_exchange, pull_cost, banner_type, pity_group.
 * 저장은 id 가 null 이면 추가, 아니면 그 게임의 행만 고친다. 제약 조건 위반은 SQLException 으로 던진다.
 */
public interface GameSettingDao {

	List<GameRow> findGames();

	GameRow findGame(long gameId);

	List<ServerRow> findServers(long gameId);

	List<RarityRow> findRarities(long gameId);

	List<CurrencyRow> findCurrencies(long gameId);

	List<ExchangeRow> findExchanges(long gameId);

	List<CostRow> findCosts(long gameId);

	List<TypeRow> findTypes(long gameId);

	List<PityGroupRow> findPityGroups(long gameId);

	/** 출현 풀 코드(character_pool) 목록 */
	List<String> findPoolCodes(long gameId);

	long saveGame(Long id, String code, String name, boolean active) throws SQLException;

	/** 기준 서버는 한 곳만 둔다. */
	void saveServer(long gameId, Long id, String code, String name, boolean base) throws SQLException;

	void saveRarity(long gameId, Long id, String code, String name, int rankNo, boolean top) throws SQLException;

	void saveCurrency(long gameId, Long id, String code, String name, String externalId, int sortOrder, boolean active) throws SQLException;

	void saveExchange(long gameId, Long id, long fromId, long toId, long fromAmount, long toAmount) throws SQLException;

	void saveCost(long gameId, Long id, long currencyId, long cost) throws SQLException;

	void saveType(long gameId, Long id, String code, String name, Long defaultRuleId, String poolCode, Integer leadDays) throws SQLException;

	/** 표 이름과 키 열은 이 클래스 안에서만 정한다(사용자 입력이 아니다). */
	int delete(String table, String idColumn, long id, long gameId) throws SQLException;
}
