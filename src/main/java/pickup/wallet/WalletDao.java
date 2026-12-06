package pickup.wallet;

import java.sql.SQLException;
import java.util.Map;

import pickup.gacha.engine.Wallet;

/** 회원이 보관하는 보유 재화(member_currency) */
public interface WalletDao {

	/** 게임 ID → 보유 재화 */
	Map<Long, Wallet> findByMember(long memberId, String usage);

	/** 그 게임의 보유 재화를 통째로 바꾼다. */
	void replace(long memberId, String usage, long gameId, Wallet wallet) throws SQLException;
}
