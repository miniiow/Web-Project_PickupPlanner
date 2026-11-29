package pickup.member;

import java.io.Serializable;

/** 세션에 두는 로그인 정보. 비밀번호 해시는 담지 않는다. */
public class LoginMember implements Serializable {

	private static final long serialVersionUID = 1L;

	public static final String ROLE_ADMIN = "ADMIN";
	public static final String ROLE_MEMBER = "MEMBER";

	private final long id;
	private final String loginId;
	private final String name;
	private final String role;

	public LoginMember(long id, String loginId, String name, String role) {
		this.id = id;
		this.loginId = loginId;
		this.name = name;
		this.role = role;
	}

	public long getId() {
		return id;
	}

	public String getLoginId() {
		return loginId;
	}

	public String getName() {
		return name;
	}

	public String getRole() {
		return role;
	}

	public boolean isAdmin() {
		return ROLE_ADMIN.equals(role);
	}
}
