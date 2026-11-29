package pickup.member.security;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * 비밀번호 해시(Sec-004). JDK 의 PBKDF2WithHmacSHA256 을 쓴다.
 * 저장 형식: pbkdf2_sha256$반복횟수$salt(Base64)$해시(Base64)
 * 반복 횟수를 값 안에 넣어 두므로 나중에 횟수를 올려도 예전 값으로 로그인할 수 있다.
 */
public final class PasswordHasher {

	private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
	private static final String PREFIX = "pbkdf2_sha256";
	private static final int ITERATIONS = 600_000;
	private static final int SALT_BYTES = 16;
	private static final int KEY_BITS = 256;
	private static final SecureRandom RANDOM = new SecureRandom();

	/** 아이디가 없을 때도 비교 시간을 비슷하게 맞추려고 쓰는 값 */
	private static final String DUMMY = hash("dummy-password-for-timing".toCharArray());

	private PasswordHasher() {
	}

	public static String hash(char[] password) {
		byte[] salt = new byte[SALT_BYTES];
		RANDOM.nextBytes(salt);
		byte[] key = derive(password, salt, ITERATIONS);
		Base64.Encoder b64 = Base64.getEncoder().withoutPadding();
		return PREFIX + "$" + ITERATIONS + "$" + b64.encodeToString(salt) + "$" + b64.encodeToString(key);
	}

	/** 저장된 값과 맞는지. 형식이 잘못된 값이면 false */
	public static boolean verify(char[] password, String stored) {
		if (stored == null) {
			return false;
		}
		String[] parts = stored.split("\\$");
		if (parts.length != 4 || !PREFIX.equals(parts[0])) {
			return false;
		}
		try {
			int iterations = Integer.parseInt(parts[1]);
			byte[] salt = Base64.getDecoder().decode(parts[2]);
			byte[] expected = Base64.getDecoder().decode(parts[3]);
			byte[] actual = derive(password, salt, iterations);
			return MessageDigest.isEqual(expected, actual);
		} catch (IllegalArgumentException e) {
			return false;
		}
	}

	/** 없는 아이디로 로그인할 때 부른다. 결과는 항상 false */
	public static boolean verifyDummy(char[] password) {
		verify(password, DUMMY);
		return false;
	}

	private static byte[] derive(char[] password, byte[] salt, int iterations) {
		PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_BITS);
		try {
			return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException(ALGORITHM + " 를 쓸 수 없습니다.", e);
		} finally {
			spec.clearPassword();
		}
	}

	/** 다 쓴 비밀번호 배열을 지운다. */
	public static void clear(char[] password) {
		if (password != null) {
			Arrays.fill(password, '\0');
		}
	}
}
