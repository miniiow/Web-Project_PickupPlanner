package pickup.game;

/** 재화 종류, 환산 비율, 뽑기 비용 조회 */
public interface CurrencyDao {

	CurrencySetup findSetup(long gameId);
}
