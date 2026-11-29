package pickup.member;

import pickup.member.security.PasswordHasher;

/** {@link MemberService} 의 기본 구현 */
public class PickupMemberService implements MemberService {

	private final MemberDao memberDao = new MemberOracleDao();

	@Override
	public LoginMember login(String loginId, char[] password) {
		MemberDao.Account account = memberDao.findAccount(loginId);
		if (account == null) {
			// 없는 아이디도 비슷한 시간이 걸리게 해서 아이디가 있는지 짐작하지 못하게 한다.
			PasswordHasher.verifyDummy(password);
			return null;
		}
		return PasswordHasher.verify(password, account.passwordHash()) ? account.member() : null;
	}
}
