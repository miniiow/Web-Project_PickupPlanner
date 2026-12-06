package pickup.rule;

/** 규칙의 보장 (rule_guarantee 테이블) */
public class RuleGuaranteeVO {

	/** 보장 종류. 뜻은 테이블_정의서.md 의 rule_guarantee 참고 */
	public enum Kind {
		/** trigger_count 번째 뽑기에서 대상 등급 픽업을 아직 못 얻었으면 픽업 확정(배너당 1회) */
		PICKUP_ONCE,
		/** 대상 등급 픽업을 마지막으로 얻은 뒤 trigger_count 번째 뽑기에서 픽업 확정. 얻으면 다시 센다 */
		TARGET_REPEAT,
		/** 처음 trigger_count 회 안에 대상 등급 픽업을 못 얻었으면, 그 뒤 처음 나온 대상 등급은 픽업(1회) */
		RARITY_BY,
		/**
		 * trigger_count 번째 뽑기를 하면 대상 등급의 첫 번째 픽업(sort_order)을 결과와 별도로 하나 더 준다(1회).
		 * 뽑은 횟수와 천장에는 영향이 없다
		 */
		BONUS_ONCE
	}

	private final long id;
	private final int seq;
	private final Kind kind;
	private final int triggerCount;
	private final Long rarityId;
	private final boolean distinctFromPrev;
	private final String description;

	public RuleGuaranteeVO(long id, int seq, Kind kind, int triggerCount, Long rarityId, boolean distinctFromPrev,
			String description) {
		this.id = id;
		this.seq = seq;
		this.kind = kind;
		this.triggerCount = triggerCount;
		this.rarityId = rarityId;
		this.distinctFromPrev = distinctFromPrev;
		this.description = description;
	}

	public long getId() {
		return id;
	}

	public int getSeq() {
		return seq;
	}

	public Kind getKind() {
		return kind;
	}

	public int getTriggerCount() {
		return triggerCount;
	}

	public Long getRarityId() {
		return rarityId;
	}

	/** 아직 얻지 못한 픽업 캐릭터 중에서 고르는지(표준의 300회) */
	public boolean isDistinctFromPrev() {
		return distinctFromPrev;
	}

	public String getDescription() {
		return description;
	}
}
