package pickup.shop;

import java.sql.SQLException;
import java.util.List;

/** 패키지와 판매 일정·구성 재화 (F-27, F-48) */
public interface PackageDao {

	List<PackageVO> findByGame(long gameId);

	/** 없으면 null */
	PackageVO find(long packageId);

	/** 패키지, 일정, 구성을 한 트랜잭션으로 저장하고 ID 를 돌려준다. */
	long save(PackageVO pack) throws SQLException;

	/** 지운다. 저장한 계획이 가리키면 사용 안 함으로 바꾸고 false */
	boolean deleteOrDisable(long packageId) throws SQLException;
}
