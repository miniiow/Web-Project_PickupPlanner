package pickup.member;

/** 회원·관리자 계정 조회 */
public interface MemberDao {

	/** 로그인 확인용. 아이디가 없으면 null */
	Account findAccount(String loginId);

	/** 로그인 정보와 저장된 비밀번호 해시. 해시는 서비스 밖으로 내보내지 않는다. */
	public record Account(LoginMember member, String passwordHash) {
	}
}
