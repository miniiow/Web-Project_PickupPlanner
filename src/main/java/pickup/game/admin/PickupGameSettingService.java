package pickup.game.admin;

import java.sql.SQLException;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;

import pickup.common.db.DataAccessException;
import pickup.common.util.Option;
import pickup.game.admin.SettingRows.CostRow;
import pickup.game.admin.SettingRows.CurrencyRow;
import pickup.game.admin.SettingRows.ExchangeRow;
import pickup.game.admin.SettingRows.GameRow;
import pickup.game.admin.SettingRows.RarityRow;
import pickup.game.admin.SettingRows.ServerRow;
import pickup.game.admin.SettingRows.TypeRow;
import pickup.rule.admin.RuleAdminDao;
import pickup.rule.admin.RuleAdminOracleDao;

/** {@link GameSettingService} 의 기본 구현 */
public class PickupGameSettingService implements GameSettingService {

	private static final Pattern CODE = Pattern.compile("[A-Za-z0-9_-]{1,30}");
	private static final long MAX_AMOUNT = 1_000_000_000L;

	private final GameSettingDao dao = new GameSettingOracleDao();
	private final RuleAdminDao ruleDao = new RuleAdminOracleDao();

	// ------------------------------------------------------------
	// 조회
	// ------------------------------------------------------------

	@Override
	public List<GameRow> getGames() {
		return dao.findGames();
	}

	@Override
	public GameRow getGame(long gameId) {
		return dao.findGame(gameId);
	}

	@Override
	public List<ServerRow> getServers(long gameId) {
		return dao.findServers(gameId);
	}

	@Override
	public List<RarityRow> getRarities(long gameId) {
		return dao.findRarities(gameId);
	}

	@Override
	public List<CurrencyRow> getCurrencies(long gameId) {
		return dao.findCurrencies(gameId);
	}

	@Override
	public List<ExchangeRow> getExchanges(long gameId) {
		return dao.findExchanges(gameId);
	}

	@Override
	public List<CostRow> getCosts(long gameId) {
		return dao.findCosts(gameId);
	}

	@Override
	public List<TypeRow> getTypes(long gameId) {
		return dao.findTypes(gameId);
	}

	@Override
	public List<String> getPoolCodes(long gameId) {
		return dao.findPoolCodes(gameId);
	}

	@Override
	public List<Option> getRuleOptions(long gameId) {
		return ruleDao.findRuleOptions(gameId);
	}

	@Override
	public String checkRarities(long gameId) {
		long tops = getRarities(gameId).stream().filter(RarityRow::top).count();
		return tops == 1 ? null : "최고 등급(is_top)은 한 개여야 합니다. 지금 " + tops + "개입니다.";
	}

	// ------------------------------------------------------------
	// F-41 게임
	// ------------------------------------------------------------

	@Override
	public Result saveGame(Long id, Form f) {
		String code = trim(f.get("code"));
		String name = trim(f.get("name"));
		if (!CODE.matcher(code).matches()) {
			return Result.fail("게임 코드는 영문·숫자·_·- 로 30자 이하여야 합니다.");
		}
		if (name.isEmpty() || name.length() > 100) {
			return Result.fail("게임 이름은 1~100자로 입력해 주세요.");
		}
		for (GameRow g : dao.findGames()) {
			if (!g.code().equals(code) && g.name().equals(name) && (id == null || g.id() != id)) {
				return Result.fail("같은 이름의 게임이 이미 있습니다.");
			}
		}
		boolean active = id == null || "Y".equals(f.get("active"));
		return run(() -> {
			long saved = dao.saveGame(id, code, name, active);
			return new Result(true, id == null ? "게임을 등록했습니다." : "게임을 수정했습니다.", saved);
		});
	}

	// ------------------------------------------------------------
	// F-42 게임 설정
	// ------------------------------------------------------------

	@Override
	public Result saveSetting(long gameId, String section, Form f) {
		Long id = longOrNull(f.get("id"));
		String code = trim(f.get("code"));
		String name = trim(f.get("name"));
		switch (section) {
			case "server" -> {
				if (!CODE.matcher(code).matches() || code.length() > 10) {
					return Result.fail("서버 코드는 영문·숫자로 10자 이하여야 합니다.");
				}
				if (name.isEmpty() || name.length() > 50) {
					return Result.fail("서버 이름은 1~50자로 입력해 주세요.");
				}
				return run(() -> {
					dao.saveServer(gameId, id, code, name, "Y".equals(f.get("base")));
					return Result.ok("서버를 저장했습니다.");
				});
			}
			case "rarity" -> {
				Integer rank = intOrNull(f.get("rankNo"));
				if (!CODE.matcher(code).matches() || code.length() > 20 || name.isEmpty() || name.length() > 30) {
					return Result.fail("등급 코드(영문·숫자 20자)와 이름(30자 이하)을 입력해 주세요.");
				}
				if (rank == null || rank < 0 || rank > 100) {
					return Result.fail("순서(rank_no)는 0~100의 정수로 입력해 주세요. 높을수록 높은 등급입니다.");
				}
				return run(() -> {
					dao.saveRarity(gameId, id, code, name, rank, "Y".equals(f.get("top")));
					String warn = checkRarities(gameId);
					return Result.ok("등급을 저장했습니다." + (warn == null ? "" : " " + warn));
				});
			}
			case "currency" -> {
				Integer order = intOrNull(f.get("sortOrder"));
				String external = trim(f.get("externalId"));
				if (!CODE.matcher(code).matches() || name.isEmpty() || name.length() > 50) {
					return Result.fail("재화 코드(영문·숫자 30자)와 이름(50자 이하)을 입력해 주세요.");
				}
				if (external.length() > 100) {
					return Result.fail("외부 ID는 100자 이하로 입력해 주세요.");
				}
				return run(() -> {
					dao.saveCurrency(gameId, id, code, name, external.isEmpty() ? null : external,
							order == null ? 0 : order, id == null || "Y".equals(f.get("active")));
					return Result.ok("재화를 저장했습니다.");
				});
			}
			case "exchange" -> {
				Long from = longOrNull(f.get("fromId"));
				Long to = longOrNull(f.get("toId"));
				Long fromAmount = longOrNull(f.get("fromAmount"));
				Long toAmount = longOrNull(f.get("toAmount"));
				if (!isCurrency(gameId, from) || !isCurrency(gameId, to) || from.equals(to)) {
					return Result.fail("서로 다른 두 재화를 골라 주세요.");
				}
				if (!positive(fromAmount) || !positive(toAmount)) {
					return Result.fail("환산 비율은 0보다 큰 정수로 입력해 주세요(F-42).");
				}
				return run(() -> {
					dao.saveExchange(gameId, id, from, to, fromAmount, toAmount);
					return Result.ok("환산 비율을 저장했습니다.");
				});
			}
			case "cost" -> {
				Long currency = longOrNull(f.get("currencyId"));
				Long cost = longOrNull(f.get("cost"));
				if (!isCurrency(gameId, currency)) {
					return Result.fail("재화를 골라 주세요.");
				}
				if (!positive(cost)) {
					return Result.fail("뽑기 1회 비용은 0보다 큰 정수로 입력해 주세요.");
				}
				return run(() -> {
					dao.saveCost(gameId, id, currency, cost);
					return Result.ok("뽑기 비용을 저장했습니다.");
				});
			}
			case "type" -> {
				Long rule = longOrNull(f.get("defaultRuleId"));
				String pool = trim(f.get("poolCode"));
				String leadText = trim(f.get("leadDays"));
				Integer lead = leadText.isEmpty() ? null : intOrNull(leadText);
				if (!CODE.matcher(code).matches() || name.isEmpty() || name.length() > 50) {
					return Result.fail("배너 종류 코드(영문·숫자 30자)와 이름(50자 이하)을 입력해 주세요.");
				}
				if (pool.isEmpty() || pool.length() > 20) {
					return Result.fail("출현 풀 코드를 20자 이하로 입력해 주세요.");
				}
				if (!leadText.isEmpty() && (lead == null || lead < 0 || lead > 3650)) {
					return Result.fail("선행 일수는 비우거나 0~3650의 정수로 입력해 주세요.");
				}
				if (rule != null && getRuleOptions(gameId).stream().noneMatch(o -> o.getId() == rule)) {
					return Result.fail("기본 규칙이 올바르지 않습니다.");
				}
				return run(() -> {
					dao.saveType(gameId, id, code, name, rule, pool, lead);
					return Result.ok("배너 종류를 저장했습니다.");
				});
			}
			default -> {
				return Result.fail("알 수 없는 항목입니다.");
			}
		}
	}

	@Override
	public Result deleteSetting(long gameId, String section, Long id) {
		if (id == null) {
			return Result.fail("지울 항목을 골라 주세요.");
		}
		String[] target = switch (section) {
			case "server" -> new String[] { "server", "server_id" };
			case "rarity" -> new String[] { "rarity", "rarity_id" };
			case "currency" -> new String[] { "currency", "currency_id" };
			case "exchange" -> new String[] { "currency_exchange", "exchange_id" };
			case "cost" -> new String[] { "pull_cost", "pull_cost_id" };
			case "type" -> new String[] { "banner_type", "banner_type_id" };
			default -> null;
		};
		if (target == null) {
			return Result.fail("알 수 없는 항목입니다.");
		}
		return run(() -> dao.delete(target[0], target[1], id, gameId) > 0
				? Result.ok("지웠습니다.")
				: Result.fail("지울 항목을 찾지 못했습니다."));
	}

	// ------------------------------------------------------------
	// 공통
	// ------------------------------------------------------------

	@FunctionalInterface
	private interface Work {
		Result run() throws SQLException;
	}

	private static Result run(Work work) {
		try {
			return work.run();
		} catch (SQLException e) {
			String message = constraintMessage(e);
			if (message != null) {
				return Result.fail(message);
			}
			throw new DataAccessException("설정 저장 실패", e);
		}
	}

	/** Oracle 제약 조건 오류를 관리자가 알아볼 문구로 바꾼다. 모르는 오류는 null */
	public static String constraintMessage(SQLException e) {
		return switch (e.getErrorCode()) {
			case 1 -> "같은 값(코드, 순서 등)이 이미 있습니다.";
			case 2292 -> "다른 데이터(배너, 캐릭터, 규칙 등)에서 쓰고 있어서 지울 수 없습니다. 사용하지 않음으로 바꿔 주세요.";
			case 2291 -> "고른 값이 올바르지 않습니다.";
			case 2290 -> "입력한 값이 규칙(범위)에 맞지 않습니다.";
			default -> null;
		};
	}

	private boolean isCurrency(long gameId, Long id) {
		return id != null && getCurrencies(gameId).stream().anyMatch(c -> c.id() == id);
	}

	private static boolean positive(Long value) {
		return value != null && value > 0 && value <= MAX_AMOUNT;
	}

	static String trim(String value) {
		return value == null ? "" : value.trim();
	}

	static Long longOrNull(String value) {
		return parse(value, Long::valueOf);
	}

	static Integer intOrNull(String value) {
		return parse(value, Integer::valueOf);
	}

	private static <T> T parse(String value, Function<String, T> parser) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return parser.apply(value.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
