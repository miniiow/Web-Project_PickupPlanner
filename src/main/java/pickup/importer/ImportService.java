package pickup.importer;

import java.util.List;
import java.util.Map;

import jakarta.servlet.ServletContext;

/**
 * 게임 데이터 가져오기.
 * <ul>
 * <li>F-50 파일 가져오기, F-51 자동 가져오기: 공개 데이터를 읽어 DB 와 비교하고, 새로 생긴 것과 바뀐 것을 확인 대기 항목으로 둔다.</li>
 * <li>F-52 목록, F-53 반영·제외: 반영하면 본 테이블에 넣는다. 캐릭터를 먼저 반영한다.</li>
 * </ul>
 */
public interface ImportService {

	String ENTITY_BANNER = "BANNER";

	String ENTITY_CHARACTER = "CHARACTER";

	String ENTITY_EVENT = "EVENT";

	/** 파일로 올릴 수 있는 데이터 이름(설정의 url.이름과 같다) */
	List<String> FILE_KEYS = List.of("krGacha", "cnGacha", "poolDetail", "krCharacter",
			"cnCharacter", "krActivity", "cnActivity");

	public record RunResult(boolean ok, String message, List<String> warnings) {
	}

	/**
	 * @param uploads 관리자가 올린 파일(이름 → 내용). 없는 것은 설정의 주소에서 받는다.
	 */
	RunResult run(ServletContext context, long gameId, Long memberId, Map<String, String> uploads);

	List<ImportDao.ItemRow> getWaitingItems(long gameId);

	List<ImportDao.BatchRow> getRecentBatches(long gameId);

	/** 고른 항목을 반영한다. 캐릭터를 먼저 반영하고, 항목마다 따로 처리해서 하나가 실패해도 나머지는 반영한다. */
	List<String> apply(long gameId, List<Long> itemIds, Long memberId);

	int exclude(long gameId, List<Long> itemIds, Long memberId);
}
