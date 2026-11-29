package pickup.game.admin;

/** 게임 설정 화면(F-41, F-42)에 보이는 행들. 화면에서 그대로 읽는다. */
public final class SettingRows {

	private SettingRows() {
	}

	public record GameRow(long id, String code, String name, boolean active) {
	}

	public record ServerRow(long id, String code, String name, boolean base) {
	}

	public record RarityRow(long id, String code, String name, int rankNo, boolean top) {
	}

	public record CurrencyRow(long id, String code, String name, String externalId, int sortOrder, boolean active) {
	}

	public record ExchangeRow(long id, long fromId, long toId, long fromAmount, long toAmount) {
	}

	public record CostRow(long id, long currencyId, long costPerPull) {
	}

	public record TypeRow(long id, String code, String name, Long defaultRuleId, String poolCode, Integer leadDays) {
	}

	public record PityGroupRow(long id, String code, String name) {
	}
}
