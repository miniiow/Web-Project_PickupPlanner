package pickup.income;

import java.time.LocalDate;

/** 정기 수입 (income 테이블) */
public class IncomeVO {

	public static final String DAILY = "DAILY";
	public static final String WEEKLY = "WEEKLY";
	public static final String MONTHLY = "MONTHLY";

	private final Long id;
	private final long gameId;
	private final long currencyId;
	private final String name;
	private final long amount;
	private final String periodType;
	private final LocalDate startDate;
	private final LocalDate endDate;
	private final boolean active;

	public IncomeVO(Long id, long gameId, long currencyId, String name, long amount, String periodType,
			LocalDate startDate, LocalDate endDate, boolean active) {
		this.id = id;
		this.gameId = gameId;
		this.currencyId = currencyId;
		this.name = name;
		this.amount = amount;
		this.periodType = periodType;
		this.startDate = startDate;
		this.endDate = endDate;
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

	public long getAmount() {
		return amount;
	}

	public String getPeriodType() {
		return periodType;
	}

	public String getPeriodName() {
		return switch (periodType) {
			case DAILY -> "매일";
			case WEEKLY -> "매주";
			default -> "매월";
		};
	}

	public LocalDate getStartDate() {
		return startDate;
	}

	/** 끝나지 않으면 null */
	public LocalDate getEndDate() {
		return endDate;
	}

	public boolean isActive() {
		return active;
	}
}
