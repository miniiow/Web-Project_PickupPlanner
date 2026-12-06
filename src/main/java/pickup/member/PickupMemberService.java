package pickup.member;

import pickup.member.security.AccountRules;
import pickup.member.security.PasswordHasher;

/** {@link MemberService} 의 기본 구현 */
public class PickupMemberService implements MemberService {

	private static final int NAME_MAX = 50;

	private final MemberDao memberDao = new MemberOracleDao();

	@Override
	public MemberVO login(String loginId, char[] password) {
		MemberDao.Account account = memberDao.findAccount(loginId);
		if (account == null) {
			// 없는 아이디도 비슷한 시간이 걸리게 해서 아이디가 있는지 짐작하지 못하게 한다.
			PasswordHasher.verifyDummy(password);
			return null;
		}
		return PasswordHasher.verify(password, account.passwordHash()) ? account.member() : null;
	}

	@Override
	public String join(String loginId, char[] password, String name, String email) {
		if (isBlank(loginId) || password.length == 0 || isBlank(name) || isBlank(email)) {
			return "아이디, 비밀번호, 이름, 이메일 주소를 모두 입력해 주세요.";
		}
		String problem = AccountRules.checkLoginId(loginId);
		if (problem == null) {
			problem = AccountRules.checkPassword(password);
		}
		if (problem == null) {
			problem = checkProfile(name, email);
		}
		if (problem != null) {
			return problem;
		}
		// 아이디 중복은 UNIQUE 제약으로 확인한다(동시에 가입해도 하나만 된다).
		return memberDao.insert(loginId, PasswordHasher.hash(password), name.trim(), email.trim())
				? null : "이미 사용 중인 아이디입니다.";
	}

	@Override
	public MemberProfileVO getProfile(long memberId) {
		return memberDao.findProfile(memberId);
	}

	@Override
	public String update(long memberId, String name, String email, char[] currentPassword, char[] newPassword) {
		if (isBlank(name) || isBlank(email)) {
			return "이름과 이메일 주소를 입력해 주세요.";
		}
		String problem = checkProfile(name, email);
		if (problem != null) {
			return problem;
		}
		String newHash = null;
		if (newPassword.length > 0) {
			if (currentPassword.length == 0
					|| !PasswordHasher.verify(currentPassword, memberDao.findPasswordHash(memberId))) {
				return "기존 비밀번호가 맞지 않아 저장하지 않았습니다.";
			}
			problem = AccountRules.checkPassword(newPassword);
			if (problem != null) {
				return problem;
			}
			newHash = PasswordHasher.hash(newPassword);
		}
		memberDao.update(memberId, name.trim(), email.trim(), newHash);
		return null;
	}

	@Override
	public String withdraw(MemberVO member) {
		if (member.isAdmin()) {
			return "관리자 계정은 탈퇴할 수 없습니다.";
		}
		memberDao.delete(member.getId());
		return null;
	}

	private static String checkProfile(String name, String email) {
		if (name.trim().length() > NAME_MAX) {
			return "이름은 " + NAME_MAX + "자 이하로 입력해 주세요.";
		}
		return AccountRules.checkEmail(email.trim());
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
