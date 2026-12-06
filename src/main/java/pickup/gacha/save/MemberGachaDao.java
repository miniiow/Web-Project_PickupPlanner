package pickup.gacha.save;

import java.sql.Connection;
import java.sql.SQLException;

import pickup.gacha.SimBanner;
import pickup.gacha.engine.GachaState;

/** 회원의 천장 상태와 배너 진행(F-16): pity_state, banner_progress, banner_guarantee_use, banner_obtained */
public interface MemberGachaDao {

	/** 저장된 상태를 state 의 이 배너에 채운다. 저장된 것이 없으면 처음 상태로 만든다. */
	void load(long memberId, SimBanner banner, GachaState state);

	/** 이 배너의 상태를 저장한다. 부른 쪽의 트랜잭션 안에서 한다. */
	void save(Connection conn, long memberId, SimBanner banner, GachaState state) throws SQLException;
}
