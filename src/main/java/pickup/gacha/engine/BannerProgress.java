package pickup.gacha.engine;

import java.io.Serializable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import pickup.banner.character.CharacterInfo;

/**
 * 배너 하나에서의 진행 상태. 보장 판정에 쓴다.
 * 회원은 2차에서 banner_progress, banner_guarantee_use 테이블에 저장한다.
 */
public class BannerProgress implements Serializable {

	private static final long serialVersionUID = 1L;

	private int pullCount;
	private final HashSet<Long> obtainedPickups = new HashSet<>();
	private final HashMap<Long, Integer> guaranteeUsed = new HashMap<>();
	private final HashMap<Long, Integer> sinceTarget = new HashMap<>();
	private final LinkedHashMap<Long, Integer> rarityCounts = new LinkedHashMap<>();
	private LinkedHashMap<Long, ObtainedCharacter> obtainedCharacters = new LinkedHashMap<>();

	/** 이 배너에서 뽑은 횟수 */
	public int getPullCount() {
		return pullCount;
	}

	void increasePullCount() {
		pullCount++;
	}

	void setPullCount(int pullCount) {
		this.pullCount = Math.max(0, pullCount);
	}

	/** 이 배너에서 얻은 픽업 캐릭터 */
	public Set<Long> getObtainedPickups() {
		return obtainedPickups;
	}

	public boolean isGuaranteeUsed(long guaranteeId) {
		return guaranteeUsed.getOrDefault(guaranteeId, 0) > 0;
	}

	void markGuaranteeUsed(long guaranteeId) {
		guaranteeUsed.merge(guaranteeId, 1, Integer::sum);
	}

	/** TARGET_REPEAT 보장에서 대상을 마지막으로 얻은 뒤 뽑은 횟수 */
	public int getSinceTarget(long guaranteeId) {
		return sinceTarget.getOrDefault(guaranteeId, 0);
	}

	void setSinceTarget(long guaranteeId, int count) {
		sinceTarget.put(guaranteeId, count);
	}

	/** 등급(rarity_id)별로 나온 횟수 */
	public Map<Long, Integer> getRarityCounts() {
		return rarityCounts;
	}

	void countRarity(long rarityId) {
		rarityCounts.merge(rarityId, 1, Integer::sum);
	}

	/**
	 * 이 배너에서 나온 캐릭터(캐릭터 ID → 횟수 등). 나온 순서대로.
	 * 예전에 저장된 세션에는 이 칸이 없을 수 있어 처음 쓸 때 만든다.
	 */
	public Map<Long, ObtainedCharacter> getObtainedCharacters() {
		if (obtainedCharacters == null) {
			obtainedCharacters = new LinkedHashMap<>();
		}
		return obtainedCharacters;
	}

	void recordCharacter(CharacterInfo character, boolean pickup, int pullNo) {
		getObtainedCharacters().computeIfAbsent(character.getId(), id -> new ObtainedCharacter(character, pickup, pullNo))
				.add(character, pickup);
	}
}
