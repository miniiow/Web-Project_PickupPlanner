package pickup.banner.character;

import java.math.BigDecimal;

/** 배너에 나오는 캐릭터 한 명. 픽업 여부와 화면에 보일 기본 확률을 함께 담는다. */
public class CharacterInfo {

	private final long id;
	private final String name;
	private final long rarityId;
	private final String rarityName;
	private final int rankNo;
	private final boolean released;
	private boolean pickup;
	private BigDecimal weight = BigDecimal.ONE;
	private int sortOrder;
	private BigDecimal rate;
	private String imagePath;

	public CharacterInfo(long id, String name, long rarityId, String rarityName, int rankNo, boolean released) {
		this.id = id;
		this.name = name;
		this.rarityId = rarityId;
		this.rarityName = rarityName;
		this.rankNo = rankNo;
		this.released = released;
	}

	public long getId() {
		return id;
	}

	public String getName() {
		return name;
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

	/** 기준 서버(한국 서버)에 출시된 캐릭터인지. false 면 이름이 중국 서버 이름(임시)일 수 있다. */
	public boolean isReleased() {
		return released;
	}

	public boolean isPickup() {
		return pickup;
	}

	public void setPickup(boolean pickup) {
		this.pickup = pickup;
	}

	public BigDecimal getWeight() {
		return weight;
	}

	public void setWeight(BigDecimal weight) {
		this.weight = weight;
	}

	/** 이미지 폴더 안의 상대 경로(F-54). 없으면 null */
	public String getImagePath() {
		return imagePath;
	}

	public void setImagePath(String imagePath) {
		this.imagePath = imagePath;
	}

	/** 픽업 표시 순서(banner_pickup.sort_order) */
	public int getSortOrder() {
		return sortOrder;
	}

	public void setSortOrder(int sortOrder) {
		this.sortOrder = sortOrder;
	}

	/** 1회 뽑기에서 이 캐릭터가 나올 기본 확률(%). 천장으로 오르는 확률은 넣지 않는다. 규칙이 없으면 null. */
	public BigDecimal getRate() {
		return rate;
	}

	public void setRate(BigDecimal rate) {
		this.rate = rate;
	}

	/** 화면용 확률(소수 넷째 자리까지, 뒤의 0 은 지움). 예: 0.5, 0.025, 0.0238 */
	public String getRateText() {
		if (rate == null) {
			return null;
		}
		return rate.setScale(4, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
	}
}
