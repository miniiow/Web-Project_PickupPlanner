package pickup.event;

import java.sql.SQLException;
import java.util.List;

/** 이벤트와 일정·보상 (F-23, F-47) */
public interface EventDao {

	/** 일정·보상을 채운 목록. 새로 만든 것부터 */
	List<EventVO> findByGame(long gameId);

	/** 없으면 null */
	EventVO find(long eventId);

	/** 이벤트, 일정, 보상을 한 트랜잭션으로 저장하고 ID 를 돌려준다. */
	long save(EventVO event) throws SQLException;

	/**
	 * 지운다. 저장한 계획이나 패키지가 가리키면 지우지 않고 사용 안 함으로 바꾼다.
	 *
	 * @return 지웠으면 true, 사용 안 함으로 바꿨으면 false
	 */
	boolean deleteOrDisable(long eventId) throws SQLException;
}
