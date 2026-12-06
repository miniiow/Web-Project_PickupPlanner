package pickup.wallet;

import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import pickup.gacha.engine.Wallet;
import pickup.game.CurrencySetup;
import pickup.member.MemberVO;

/**
 * 보유 재화 보관. 시뮬레이터에서 쓰는 재화(SIM)와 확률 계산·플래너에서 쓰는 재화(CALC)를 따로 둔다.
 * 뽑기로 줄어드는 것은 SIM 뿐이다. 비회원은 세션에만 두고, 회원은 DB 에도 저장해 로그인할 때 다시 불러온다.
 */
public interface WalletService {

	String SIM = "SIM";
	String CALC = "CALC";

	/** problem 이 있으면 wallet 은 null */
	public record Parsed(Wallet wallet, String problem) {
	}

	/** 입력(cur_재화ID)을 읽는다. 비운 재화는 0, 0 이상의 정수만 받는다(Sec-005). */
	Parsed read(HttpServletRequest request, CurrencySetup setup);

	/** 세션의 게임 ID → 보유 재화 */
	Map<Long, Wallet> wallets(HttpSession session, String usage);

	/**
	 * 세션에 두고, 회원이면 DB 에도 저장한다.
	 *
	 * @param member 비회원이면 null
	 * @return 회원인데 DB 에 저장하지 못했으면 false(세션에는 남는다)
	 */
	boolean put(HttpSession session, MemberVO member, String usage, long gameId, Wallet wallet);

	/** 로그인할 때 세션의 보유 재화를 회원이 저장해 둔 것으로 바꾼다. */
	void restore(HttpSession session, long memberId);
}
