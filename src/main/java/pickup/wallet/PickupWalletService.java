package pickup.wallet;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import pickup.common.db.DataAccessException;
import pickup.common.web.Params;
import pickup.gacha.SimulatorSession;
import pickup.gacha.engine.Wallet;
import pickup.game.CurrencySetup;
import pickup.game.CurrencyVO;
import pickup.member.MemberVO;

/** {@link WalletService} 의 기본 구현 */
public class PickupWalletService implements WalletService {

	private static final Logger LOG = Logger.getLogger(WalletService.class.getName());
	/** 재화 입력의 최대값(Sec-005) */
	private static final long MAX_AMOUNT = 1_000_000_000L;
	private static final String CALC_WALLETS = "calcWallets";

	private final WalletDao walletDao = new WalletOracleDao();

	@Override
	public Parsed read(HttpServletRequest request, CurrencySetup setup) {
		Wallet wallet = new Wallet();
		for (CurrencyVO currency : setup.getCurrencies()) {
			String raw = request.getParameter("cur_" + currency.getId());
			if (raw == null || raw.isBlank()) {
				wallet.setBalance(currency.getId(), 0);
				continue;
			}
			Long amount = Params.toLong(raw.replace(",", ""));
			if (amount == null || amount < 0 || amount > MAX_AMOUNT) {
				return new Parsed(null, currency.getName() + " 수량은 0부터 " + MAX_AMOUNT + "까지의 정수로 입력해 주세요.");
			}
			wallet.setBalance(currency.getId(), amount);
		}
		return new Parsed(wallet, null);
	}

	@Override
	@SuppressWarnings("unchecked")
	public Map<Long, Wallet> wallets(HttpSession session, String usage) {
		if (SIM.equals(usage)) {
			return SimulatorSession.wallets(session);
		}
		synchronized (session) {
			HashMap<Long, Wallet> map = (HashMap<Long, Wallet>) session.getAttribute(CALC_WALLETS);
			if (map == null) {
				map = new HashMap<>();
				session.setAttribute(CALC_WALLETS, map);
			}
			return map;
		}
	}

	@Override
	public boolean put(HttpSession session, MemberVO member, String usage, long gameId, Wallet wallet) {
		HashMap<Long, Wallet> map = (HashMap<Long, Wallet>) wallets(session, usage);
		map.put(gameId, wallet);
		// 세션 안의 객체를 바꿨으므로 다시 넣는다.
		session.setAttribute(CALC.equals(usage) ? CALC_WALLETS : "wallets", map);
		if (member == null) {
			return true;
		}
		try {
			synchronized (wallet) {
				walletDao.replace(member.getId(), usage, gameId, wallet);
			}
			return true;
		} catch (SQLException | DataAccessException e) {
			LOG.log(Level.WARNING, "보유 재화 저장 실패", e);
			return false;
		}
	}

	@Override
	public void restore(HttpSession session, long memberId) {
		session.removeAttribute(CALC_WALLETS);
		SimulatorSession.saveWallets(session, new HashMap<>());
		try {
			SimulatorSession.saveWallets(session, new HashMap<>(walletDao.findByMember(memberId, SIM)));
			session.setAttribute(CALC_WALLETS, new HashMap<>(walletDao.findByMember(memberId, CALC)));
		} catch (DataAccessException e) {
			// 불러오지 못해도 로그인은 되게 한다.
			LOG.log(Level.WARNING, "보유 재화 불러오기 실패", e);
		}
	}
}
