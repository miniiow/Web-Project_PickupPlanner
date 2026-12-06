package pickup.shop;

import java.sql.SQLException;
import java.util.List;

/** 오리지늄 판매 구간 (F-28, F-49) */
public interface ProductDao {

	/** 금액이 싼 것부터 */
	List<ProductVO> findByGame(long gameId);

	void save(ProductVO product) throws SQLException;

	/** 지운다. 저장한 계획이 가리키면 사용 안 함으로 바꾸고 false */
	boolean deleteOrDisable(long gameId, long productId) throws SQLException;
}
