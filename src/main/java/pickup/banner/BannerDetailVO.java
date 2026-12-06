package pickup.banner;

import java.util.ArrayList;
import java.util.List;

import pickup.banner.character.RarityGroupVO;

/** 배너 출현 목록 화면(F-60)에 보일 내용 */
public class BannerDetailVO {

	/** 출현 목록을 어디서 가져왔는지 */
	public enum AvailSource {
		/** 배너별 출현 목록(banner_avail) */
		BANNER,
		/** 배너 종류의 기본 출현 풀(character_pool) */
		POOL
	}

	private final long id;
	private final long gameId;
	private final String gameName;
	private final String name;
	private final String note;
	private final String typeCode;
	private final String typeName;
	private final long ruleId;
	private final String ruleName;
	private final String poolCode;
	private AvailSource availSource;
	private String imagePath;
	private final List<BannerScheduleVO> schedules = new ArrayList<>();
	private final List<RarityGroupVO> rarityGroups = new ArrayList<>();

	public BannerDetailVO(long id, long gameId, String gameName, String name, String note, String typeCode,
			String typeName, long ruleId, String ruleName, String poolCode) {
		this.id = id;
		this.gameId = gameId;
		this.gameName = gameName;
		this.name = name;
		this.note = note;
		this.typeCode = typeCode;
		this.typeName = typeName;
		this.ruleId = ruleId;
		this.ruleName = ruleName;
		this.poolCode = poolCode;
	}

	public long getId() {
		return id;
	}

	public long getGameId() {
		return gameId;
	}

	public String getGameName() {
		return gameName;
	}

	public String getName() {
		return name;
	}

	public String getNote() {
		return note;
	}

	public String getTypeCode() {
		return typeCode;
	}

	public String getTypeName() {
		return typeName;
	}

	public long getRuleId() {
		return ruleId;
	}

	public String getRuleName() {
		return ruleName;
	}

	public String getPoolCode() {
		return poolCode;
	}

	public AvailSource getAvailSource() {
		return availSource;
	}

	public void setAvailSource(AvailSource availSource) {
		this.availSource = availSource;
	}

	/** 이미지 폴더 안의 위치. 등록한 이미지가 없으면 null */
	public String getImagePath() {
		return imagePath;
	}

	public void setImagePath(String imagePath) {
		this.imagePath = imagePath;
	}

	public List<BannerScheduleVO> getSchedules() {
		return schedules;
	}

	public List<RarityGroupVO> getRarityGroups() {
		return rarityGroups;
	}

	public int getCharacterCount() {
		int count = 0;
		for (RarityGroupVO group : rarityGroups) {
			count += group.getTotalCount();
		}
		return count;
	}
}
