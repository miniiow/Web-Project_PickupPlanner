package pickup.gacha;

import java.util.HashMap;
import java.util.List;

import jakarta.servlet.http.HttpSession;

import pickup.gacha.engine.GachaState;
import pickup.gacha.engine.PullResult;
import pickup.gacha.engine.Wallet;

/**
 * 시뮬레이터가 세션에 두는 값(비회원 상태 유지, F-15). 시뮬레이터 화면·처리 컨트롤러와 계정 연동이 같이 쓴다.
 * <ul>
 * <li>천장·배너 진행 상태(GachaState)</li>
 * <li>게임별 보유 재화(Wallet), 뽑기 방식(자유/내 재화)</li>
 * <li>배너별 마지막 뽑기 결과, 다음 화면에 한 번 보일 안내 문구</li>
 * </ul>
 */
public final class SimulatorSession {

	private static final String STATE = "gachaState";
	private static final String WALLETS = "wallets";
	private static final String MODE = "pullMode";
	private static final String LAST_RESULTS = "lastPullResults";
	private static final String FLASH = "simulatorFlash";

	public static final String MODE_FREE = "FREE";
	public static final String MODE_WALLET = "WALLET";

	private SimulatorSession() {
	}

	public static GachaState state(HttpSession session) {
		synchronized (session) {
			GachaState state = (GachaState) session.getAttribute(STATE);
			if (state == null) {
				state = new GachaState();
				session.setAttribute(STATE, state);
			}
			return state;
		}
	}

	/** 세션 안의 객체를 바꿨을 때 다시 넣어 세션 저장에도 반영되게 한다. */
	public static void saveState(HttpSession session, GachaState state) {
		session.setAttribute(STATE, state);
	}

	/** 로그인할 때 비회원의 천장 상태와 뽑기 결과를 버린다(F-02). */
	public static void discard(HttpSession session) {
		session.removeAttribute(STATE);
		session.removeAttribute(LAST_RESULTS);
		session.removeAttribute(FLASH);
	}

	/** 게임 ID → 보유 재화 */
	@SuppressWarnings("unchecked")
	public static HashMap<Long, Wallet> wallets(HttpSession session) {
		synchronized (session) {
			HashMap<Long, Wallet> map = (HashMap<Long, Wallet>) session.getAttribute(WALLETS);
			if (map == null) {
				map = new HashMap<>();
				session.setAttribute(WALLETS, map);
			}
			return map;
		}
	}

	public static void saveWallets(HttpSession session, HashMap<Long, Wallet> wallets) {
		session.setAttribute(WALLETS, wallets);
	}

	public static String mode(HttpSession session) {
		Object mode = session.getAttribute(MODE);
		return mode == null ? MODE_FREE : mode.toString();
	}

	public static void setMode(HttpSession session, String mode) {
		session.setAttribute(MODE, MODE_WALLET.equals(mode) ? MODE_WALLET : MODE_FREE);
	}

	/** 배너 ID → 마지막 뽑기 결과 */
	@SuppressWarnings("unchecked")
	public static HashMap<Long, List<PullResult>> lastResults(HttpSession session) {
		synchronized (session) {
			HashMap<Long, List<PullResult>> map = (HashMap<Long, List<PullResult>>) session.getAttribute(LAST_RESULTS);
			if (map == null) {
				map = new HashMap<>();
				session.setAttribute(LAST_RESULTS, map);
			}
			return map;
		}
	}

	public static void saveLastResults(HttpSession session, HashMap<Long, List<PullResult>> results) {
		session.setAttribute(LAST_RESULTS, results);
	}

	/** 다음 시뮬레이터 화면에 한 번만 보일 안내 */
	public static void setFlash(HttpSession session, String message) {
		if (message != null) {
			session.setAttribute(FLASH, message);
		}
	}

	public static String takeFlash(HttpSession session) {
		Object flash = session.getAttribute(FLASH);
		session.removeAttribute(FLASH);
		return flash == null ? null : flash.toString();
	}
}
