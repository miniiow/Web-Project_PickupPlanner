package pickup.member;

/** 로그인(F-02), 회원가입(F-01), 내 정보 조회·수정(F-04, F-05), 탈퇴(F-06) */
public interface MemberService {

	/** 맞으면 로그인 정보, 아이디가 없거나 비밀번호가 틀리면 null */
	MemberVO login(String loginId, char[] password);

	/** 문제가 있으면 안내 문구, 가입했으면 null */
	String join(String loginId, char[] password, String name, String email);

	MemberProfileVO getProfile(long memberId);

	/**
	 * newPassword 가 비어 있으면 비밀번호는 바꾸지 않는다.
	 *
	 * @return 문제가 있으면 안내 문구, 저장했으면 null
	 */
	String update(long memberId, String name, String email, char[] currentPassword, char[] newPassword);

	/** 문제가 있으면 안내 문구, 탈퇴했으면 null. 회원의 데이터도 함께 지운다(Data-004). */
	String withdraw(MemberVO member);
}
