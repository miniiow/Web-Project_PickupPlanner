package pickup.gacha.save;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

import pickup.common.db.DBUtil;
import pickup.gacha.SimBanner;
import pickup.gacha.engine.GachaState;
import pickup.record.RecordDao;
import pickup.record.RecordDraft;
import pickup.record.RecordOracleDao;

/** {@link MemberGachaService} 의 기본 구현 */
public class PickupMemberGachaService implements MemberGachaService {

	private static final Logger LOG = Logger.getLogger(MemberGachaService.class.getName());

	private final MemberGachaDao gachaDao = new MemberGachaOracleDao();
	private final RecordDao recordDao = new RecordOracleDao();

	@Override
	public void load(long memberId, SimBanner banner, GachaState state) {
		if (banner.getRule() != null) {
			synchronized (state) {
				gachaDao.load(memberId, banner, state);
			}
		}
	}

	@Override
	public boolean save(long memberId, SimBanner banner, GachaState state, RecordDraft record) {
		if (banner.getRule() == null) {
			return true;
		}
		try (Connection conn = DBUtil.getConnection()) {
			conn.setAutoCommit(false);
			try {
				synchronized (state) {
					gachaDao.save(conn, memberId, banner, state);
				}
				if (record != null) {
					recordDao.insert(conn, memberId, record);
				}
				conn.commit();
				return true;
			} catch (SQLException e) {
				conn.rollback();
				throw e;
			}
		} catch (SQLException e) {
			LOG.log(Level.WARNING, "뽑기 상태 저장 실패", e);
			return false;
		}
	}
}
