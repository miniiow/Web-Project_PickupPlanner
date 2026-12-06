package pickup.gacha.save;

import pickup.gacha.SimBanner;
import pickup.gacha.engine.GachaState;
import pickup.record.RecordDraft;

/** 회원의 천장 상태 저장·불러오기(F-16)와 뽑기 기록 저장(F-36) */
public interface MemberGachaService {

	/** 저장해 둔 상태를 불러와 state 에 채운다. 규칙이 없는 배너는 그대로 둔다. */
	void load(long memberId, SimBanner banner, GachaState state);

	/**
	 * 상태를 저장하고, record 가 있으면 기록도 함께 저장한다.
	 *
	 * @return 저장하지 못했으면 false
	 */
	boolean save(long memberId, SimBanner banner, GachaState state, RecordDraft record);
}
