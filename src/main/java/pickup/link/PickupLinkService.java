package pickup.link;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

import jakarta.servlet.ServletContext;

import pickup.common.util.Json;
import pickup.game.GameVO;
import pickup.game.admin.GameSettingDao;
import pickup.game.admin.GameSettingOracleDao;
import pickup.game.admin.SettingRows.CurrencyRow;
import pickup.importer.source.SourceConfig;

/** {@link LinkService} 의 기본 구현 */
public class PickupLinkService implements LinkService {

	private static final Pattern EMAIL = Pattern.compile("[^@\\s]{1,64}@[^@\\s]{1,255}");
	private static final Pattern CODE = Pattern.compile("[0-9A-Za-z]{4,12}");
	private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

	private final GameSettingDao gameDao = new GameSettingOracleDao();

	@Override
	public Setup setup(ServletContext context, GameVO game) {
		try {
			SourceConfig config = SourceConfig.load(context, game.getCode());
			if (config == null || config.linkUrl() == null || config.linkServer().isEmpty()) {
				return null;
			}
			return new Setup(config.linkUrl(), config.linkServer());
		} catch (IOException e) {
			return null;
		}
	}

	@Override
	public String checkEmail(String email) {
		return email != null && EMAIL.matcher(email).matches() ? null : "이메일 주소를 확인해 주세요.";
	}

	@Override
	public Result sendCode(Setup setup, String email) {
		String problem = checkEmail(email);
		if (problem != null) {
			return Result.fail(problem);
		}
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("server", setup.server());
		body.put("email", email);
		Map<String, Object> response = call(setup.url() + "/send-code", body, Duration.ofSeconds(30));
		return Boolean.TRUE.equals(response.get("ok"))
				? new Result(true, "인증 코드를 보냈습니다. 게임 계정 이메일을 확인해 주세요.", Map.of())
				: Result.fail(errorOf(response));
	}

	@Override
	public Result fetch(Setup setup, long gameId, String email, String code) {
		String problem = checkEmail(email);
		if (problem != null) {
			return Result.fail(problem);
		}
		if (code == null || !CODE.matcher(code).matches()) {
			return Result.fail("인증 코드를 확인해 주세요.");
		}
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("server", setup.server());
		body.put("email", email);
		body.put("code", code);
		Map<String, Object> response = call(setup.url() + "/sync", body, Duration.ofSeconds(90));
		if (!Boolean.TRUE.equals(response.get("ok"))) {
			return Result.fail(errorOf(response));
		}
		Map<String, Object> items = Json.obj(response, "items");
		Map<Long, Long> balances = new LinkedHashMap<>();
		StringBuilder summary = new StringBuilder();
		StringBuilder missing = new StringBuilder();
		for (CurrencyRow currency : gameDao.findCurrencies(gameId)) {
			if (currency.externalId() == null || !currency.active()) {
				continue;
			}
			Long count = items == null ? null : Json.num(items, currency.externalId());
			if (count != null && count >= 0) {
				balances.put(currency.id(), count);
				summary.append(summary.length() == 0 ? "" : ", ").append(currency.name()).append(' ').append(count);
			} else {
				// 못 가져온 재화는 0 으로 채우지 않고 입력한 값을 그대로 둔다.
				missing.append(missing.length() == 0 ? "" : ", ").append(currency.name());
			}
		}
		if (balances.isEmpty()) {
			return Result.fail("게임 계정에서 재화를 찾지 못했습니다. 재화의 외부 ID 설정을 확인하거나 직접 입력해 주세요(F-57).");
		}
		String message = "게임 계정에서 재화를 가져왔습니다: " + summary + ". 값은 고칠 수 있습니다.";
		if (missing.length() > 0) {
			message += " 가져오지 못한 재화(" + missing + ")는 직접 입력해 주세요.";
		}
		return new Result(true, message, balances);
	}

	/** 도우미 호출. 실패하면 {"ok": false, "error": ...} 모양으로 돌려준다. */
	private static Map<String, Object> call(String url, Map<String, Object> body, Duration timeout) {
		try {
			HttpRequest request = HttpRequest.newBuilder(URI.create(url))
					.timeout(timeout)
					.header("Content-Type", "application/json; charset=utf-8")
					.POST(HttpRequest.BodyPublishers.ofString(Json.write(body), StandardCharsets.UTF_8))
					.build();
			HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
			Map<String, Object> map = Json.obj(Json.parse(response.body()));
			return map == null ? failure("연동 도우미의 응답을 읽지 못했습니다.") : map;
		} catch (IOException e) {
			return failure("연동 도우미에 연결하지 못했습니다. 도우미(link-helper)가 켜져 있는지 확인해 주세요.");
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return failure("연동이 중단되었습니다.");
		} catch (IllegalArgumentException e) {
			return failure("연동 도우미의 응답을 읽지 못했습니다.");
		}
	}

	private static Map<String, Object> failure(String message) {
		Map<String, Object> map = new LinkedHashMap<>();
		map.put("ok", false);
		map.put("error", message);
		return map;
	}

	private static String errorOf(Map<String, Object> response) {
		String error = Json.str(response, "error");
		return "연동에 실패했습니다. " + (error == null ? "" : error) + " 재화를 직접 입력해서 계속 쓸 수 있습니다(F-57).";
	}
}
