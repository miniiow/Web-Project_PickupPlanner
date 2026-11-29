package pickup.member;


/** 로그인(F-02). 입력한 비밀번호를 같은 방식으로 해시해서 저장된 값과 비교한다(Sec-004). */
public interface MemberService {

	/** 맞으면 로그인 정보, 아이디가 없거나 비밀번호가 틀리면 null */
	LoginMember login(String loginId, char[] password);
}
