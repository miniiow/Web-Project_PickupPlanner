package pickup.member.security;

import java.util.regex.Pattern;

/** 회원 아이디·비밀번호·이메일 규칙(F-01). 관리자 계정에도 같은 규칙을 쓴다. */
public final class AccountRules {

	private static final Pattern LOGIN_ID = Pattern.compile("[A-Za-z0-9]{1,20}");
	private static final String SPECIALS = "!@#$%^&*";

	private AccountRules() {
	}

	/** 문제가 없으면 null */
	public static String checkLoginId(String loginId) {
		if (loginId == null || !LOGIN_ID.matcher(loginId).matches()) {
			return "아이디는 영문 대/소문자와 숫자로 20자 이하여야 합니다.";
		}
		return null;
	}

	/**
	 * 영문, 숫자, 특수문자(! @ # $ % ^ &amp; *) 중 2종류 이상이면 10자 이상, 3종류 이상이면 8자 이상.
	 * 연속된 숫자(123, 321 처럼 3자리 이상)는 쓸 수 없다. 문제가 없으면 null
	 */
	public static String checkPassword(char[] password) {
		if (password == null || password.length == 0) {
			return "비밀번호를 입력해 주세요.";
		}
		boolean letter = false;
		boolean digit = false;
		boolean special = false;
		for (char c : password) {
			if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')) {
				letter = true;
			} else if (c >= '0' && c <= '9') {
				digit = true;
			} else if (SPECIALS.indexOf(c) >= 0) {
				special = true;
			} else {
				return "비밀번호에는 영문, 숫자, 특수문자(! @ # $ % ^ & *)만 쓸 수 있습니다.";
			}
		}
		int kinds = (letter ? 1 : 0) + (digit ? 1 : 0) + (special ? 1 : 0);
		if (kinds < 2) {
			return "비밀번호는 영문, 숫자, 특수문자 중 2종류 이상을 섞어야 합니다.";
		}
		int minLength = kinds >= 3 ? 8 : 10;
		if (password.length < minLength) {
			return "비밀번호는 " + kinds + "종류를 섞으면 " + minLength + "자 이상이어야 합니다.";
		}
		for (int i = 2; i < password.length; i++) {
			char a = password[i - 2];
			char b = password[i - 1];
			char c = password[i];
			if (Character.isDigit(a) && Character.isDigit(b) && Character.isDigit(c)
					&& ((b - a == 1 && c - b == 1) || (a - b == 1 && b - c == 1))) {
				return "비밀번호에 연속된 숫자(예: 123, 321)는 쓸 수 없습니다.";
			}
		}
		return null;
	}

	public static String checkEmail(String email) {
		if (email == null || email.isBlank() || !email.contains("@") || email.length() > 100) {
			return "이메일 주소는 @를 넣어 100자 이하로 입력해 주세요.";
		}
		return null;
	}
}
