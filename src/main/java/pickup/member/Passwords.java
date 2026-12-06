package pickup.member;

import jakarta.servlet.http.HttpServletRequest;

/** 폼에서 받은 비밀번호를 char 배열로 꺼낸다. 다 쓰면 PasswordHasher.clear 로 지운다. */
final class Passwords {

	private static final int MAX = 100;

	private Passwords() {
	}

	/** 없으면 빈 배열. 너무 긴 값은 잘라서 해시 계산이 오래 걸리지 않게 한다(규칙 검사에서 걸린다). */
	static char[] read(HttpServletRequest request, String name) {
		String raw = request.getParameter(name);
		if (raw == null) {
			return new char[0];
		}
		return (raw.length() > MAX ? raw.substring(0, MAX) : raw).toCharArray();
	}
}
