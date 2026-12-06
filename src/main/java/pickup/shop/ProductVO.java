package pickup.shop;

/** 유료 재화(오리지늄) 판매 구간 (currency_product 테이블) */
public class ProductVO {

	private final Long id;
	private final long gameId;
	private final long currencyId;
	private final String name;
	private final long price;
	private final long amount;
	private final boolean active;

	public ProductVO(Long id, long gameId, long currencyId, String name, long price, long amount, boolean active) {
		this.id = id;
		this.gameId = gameId;
		this.currencyId = currencyId;
		this.name = name;
		this.price = price;
		this.amount = amount;
		this.active = active;
	}

	/** 새로 만들 때는 null */
	public Long getId() {
		return id;
	}

	public long getGameId() {
		return gameId;
	}

	public long getCurrencyId() {
		return currencyId;
	}

	public String getName() {
		return name;
	}

	/** 원 */
	public long getPrice() {
		return price;
	}

	public long getAmount() {
		return amount;
	}

	public boolean isActive() {
		return active;
	}
}
