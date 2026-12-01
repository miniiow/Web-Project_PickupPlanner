package pickup.link;

import java.util.Map;

import jakarta.servlet.ServletContext;

import pickup.game.GameVO;

/**
 * 게임 계정 연동·재화 가져오기(F-56, 실험적).
 * 게임 서버와의 통신은 별도 도우미(link-helper)가 하고, 여기서는 도우미를 불러 받은 아이템 수량을
 * 재화의 외부 ID(currency.external_id)로 맞춘다. 이메일과 인증 코드는 저장하지 않는다(Sec-006).
 */
public interface LinkService {

	public record Result(boolean ok, String message, Map<Long, Long> balances) {
		static Result fail(String message) {
			return new Result(false, message, Map.of());
		}
	}

	/** 연동 설정. 연동 방법이 없는 게임이면 null */
	public record Setup(String url, String server) {
	}

	Setup setup(ServletContext context, GameVO game);

	String checkEmail(String email);

	/** 게임 계정 이메일로 인증 코드를 보낸다. */
	Result sendCode(Setup setup, String email);

	/** 인증 코드로 로그인해서 보유 재화를 가져온다. 결과는 currency_id → 수량 */
	Result fetch(Setup setup, long gameId, String email, String code);
}
