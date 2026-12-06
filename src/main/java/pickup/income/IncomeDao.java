package pickup.income;

import java.sql.SQLException;
import java.util.List;

/** 정기 수입 (F-22, F-46) */
public interface IncomeDao {

	List<IncomeVO> findByGame(long gameId);

	/** id 가 없으면 추가, 있으면 같은 게임의 행을 고친다. */
	void save(IncomeVO income) throws SQLException;

	void delete(long gameId, long incomeId) throws SQLException;
}
