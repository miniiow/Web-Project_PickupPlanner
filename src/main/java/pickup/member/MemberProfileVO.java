package pickup.member;

/** 내 정보 화면에 보이는 값(F-04). 비밀번호는 담지 않는다. */
public class MemberProfileVO {

	private final String loginId;
	private final String name;
	private final String email;

	public MemberProfileVO(String loginId, String name, String email) {
		this.loginId = loginId;
		this.name = name;
		this.email = email;
	}

	public String getLoginId() {
		return loginId;
	}

	public String getName() {
		return name;
	}

	public String getEmail() {
		return email;
	}
}
