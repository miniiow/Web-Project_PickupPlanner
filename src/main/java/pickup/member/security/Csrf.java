package pickup.member.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * 다른 사이트에서 관리자 기능을 몰래 부르지 못하게 하는 토큰.
 * 로그인할 때 세션에 만들고, 관리자 화면의 POST 폼과 로그아웃 폼에 hidden 값(_csrf)으로 넣는다.
 */
public final class Csrf {

	public static final String SESSION_KEY = "csrfToken";
	public static final String PARAM = "_csrf";
	private static final SecureRandom RANDOM = new SecureRandom();

	private Csrf() {
	}

	public static String issue(HttpSession session) {
		byte[] bytes = new byte[32];
		RANDOM.nextBytes(bytes);
		String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		session.setAttribute(SESSION_KEY, token);
		return token;
	}

	public static boolean isValid(HttpServletRequest request) {
		HttpSession session = request.getSession(false);
		if (session == null) {
			return false;
		}
		Object expected = session.getAttribute(SESSION_KEY);
		String actual = request.getParameter(PARAM);
		if (!(expected instanceof String) || actual == null) {
			return false;
		}
		return MessageDigest.isEqual(((String) expected).getBytes(StandardCharsets.UTF_8),
				actual.getBytes(StandardCharsets.UTF_8));
	}
}
