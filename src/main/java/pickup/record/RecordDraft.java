package pickup.record;

import java.util.List;

import pickup.gacha.engine.PullResult;

/** 저장할 뽑기 기록 한 건(F-36). 뽑기 1회 또는 10회가 한 건이다. */
public record RecordDraft(long gameId, long bannerId, int startMissCount, int startPullCount, String mode,
		List<PullResult> results) {

	/** 자유 뽑기 */
	public static final String MODE_FREE = "FREE";
	/** 내 재화로 뽑기 */
	public static final String MODE_OWN = "OWN";
}
