package pickup.rule.admin;

import java.util.ArrayList;
import java.util.List;

/** 확률·천장 규칙 등록·수정(F-45) 입력값. 숫자도 입력한 글자 그대로 두고 서비스가 확인한다. */
public class RuleForm {

	/** 등급 한 줄: 기본 확률과 픽업 몫 */
	public static class RateLine {
		private final long rarityId;
		private final String rarityName;
		private final int rankNo;
		private String baseRate = "";
		private String shareRate = "";

		public RateLine(long rarityId, String rarityName, int rankNo) {
			this.rarityId = rarityId;
			this.rarityName = rarityName;
			this.rankNo = rankNo;
		}

		public long getRarityId() {
			return rarityId;
		}

		public String getRarityName() {
			return rarityName;
		}

		public int getRankNo() {
			return rankNo;
		}

		public String getBaseRate() {
			return baseRate;
		}

		public void setBaseRate(String baseRate) {
			this.baseRate = baseRate == null ? "" : baseRate.trim();
		}

		public String getShareRate() {
			return shareRate;
		}

		public void setShareRate(String shareRate) {
			this.shareRate = shareRate == null ? "" : shareRate.trim();
		}
	}

	/** 보장 한 줄 */
	public static class GuaranteeLine {
		private String kind = "";
		private String triggerCount = "";
		private Long rarityId;
		private boolean distinct;
		private String description = "";

		public String getKind() {
			return kind;
		}

		public void setKind(String kind) {
			this.kind = kind == null ? "" : kind.trim();
		}

		public String getTriggerCount() {
			return triggerCount;
		}

		public void setTriggerCount(String triggerCount) {
			this.triggerCount = triggerCount == null ? "" : triggerCount.trim();
		}

		public Long getRarityId() {
			return rarityId;
		}

		public void setRarityId(Long rarityId) {
			this.rarityId = rarityId;
		}

		public boolean isDistinct() {
			return distinct;
		}

		public void setDistinct(boolean distinct) {
			this.distinct = distinct;
		}

		public String getDescription() {
			return description;
		}

		public void setDescription(String description) {
			this.description = description == null ? "" : description.trim();
		}

		/** 아무것도 입력하지 않은 줄 */
		public boolean isBlank() {
			return kind.isEmpty() && triggerCount.isEmpty() && description.isEmpty();
		}
	}

	private Long id;
	private long gameId;
	private String name = "";
	private String description = "";
	private boolean active = true;
	private String pityScope = "GROUP";
	private Long pityGroupId;
	private String newGroupCode = "";
	private String newGroupName = "";
	private Long pityRarityId;
	private String pityStartCount = "";
	private String pityStepRate = "";
	private final List<RateLine> rates = new ArrayList<>();
	private final List<GuaranteeLine> guarantees = new ArrayList<>();

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public boolean isNew() {
		return id == null;
	}

	public long getGameId() {
		return gameId;
	}

	public void setGameId(long gameId) {
		this.gameId = gameId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name == null ? "" : name.trim();
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description == null ? "" : description.trim();
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public String getPityScope() {
		return pityScope;
	}

	public void setPityScope(String pityScope) {
		this.pityScope = pityScope;
	}

	public Long getPityGroupId() {
		return pityGroupId;
	}

	public void setPityGroupId(Long pityGroupId) {
		this.pityGroupId = pityGroupId;
	}

	public String getNewGroupCode() {
		return newGroupCode;
	}

	public void setNewGroupCode(String newGroupCode) {
		this.newGroupCode = newGroupCode == null ? "" : newGroupCode.trim();
	}

	public String getNewGroupName() {
		return newGroupName;
	}

	public void setNewGroupName(String newGroupName) {
		this.newGroupName = newGroupName == null ? "" : newGroupName.trim();
	}

	public Long getPityRarityId() {
		return pityRarityId;
	}

	public void setPityRarityId(Long pityRarityId) {
		this.pityRarityId = pityRarityId;
	}

	public String getPityStartCount() {
		return pityStartCount;
	}

	public void setPityStartCount(String pityStartCount) {
		this.pityStartCount = pityStartCount == null ? "" : pityStartCount.trim();
	}

	public String getPityStepRate() {
		return pityStepRate;
	}

	public void setPityStepRate(String pityStepRate) {
		this.pityStepRate = pityStepRate == null ? "" : pityStepRate.trim();
	}

	/** 게임의 등급마다 한 줄 */
	public List<RateLine> getRates() {
		return rates;
	}

	/** 저장된 보장과 새로 넣을 빈 줄 */
	public List<GuaranteeLine> getGuarantees() {
		return guarantees;
	}
}
