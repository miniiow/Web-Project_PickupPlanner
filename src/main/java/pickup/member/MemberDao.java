package pickup.member;

/** 회원·관리자 계정 */
public interface MemberDao {

	/** 로그인 확인용. 아이디가 없으면 null */
	Account findAccount(String loginId);

	/** 로그인 정보와 저장된 비밀번호 해시. 해시는 서비스 밖으로 내보내지 않는다. */
	public record Account(MemberVO member, String passwordHash) {
	}

	/** 일반 회원을 추가한다. 이미 있는 아이디이면 false */
	boolean insert(String loginId, String passwordHash, String name, String email);

	MemberProfileVO findProfile(long memberId);

	/** 회원이 없으면 null */
	String findPasswordHash(long memberId);

	/** passwordHash 가 null 이면 비밀번호는 그대로 둔다. */
	void update(long memberId, String name, String email, String passwordHash);

	/** 일반 회원만 지운다. 회원 데이터는 ON DELETE CASCADE 로 함께 지워진다. */
	void delete(long memberId);
}
