package pickup.common.web;

/** 요청 파라미터를 숫자·열거형으로 바꾼다. 잘못된 값은 null 로 보고 기본값을 쓰게 한다(Sec-005). */
public final class Params {

	private Params() {
	}

	public static Long toLong(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return Long.valueOf(value.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}

	public static Integer toInt(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return Integer.valueOf(value.trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}

	public static <E extends Enum<E>> E toEnum(Class<E> type, String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return Enum.valueOf(type, value.trim());
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	/** 앞뒤 공백을 지우고, 비었으면 null, 너무 길면 자른다. */
	public static String trimToNull(String value, int maxLength) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		if (trimmed.isEmpty()) {
			return null;
		}
		return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
	}
}
