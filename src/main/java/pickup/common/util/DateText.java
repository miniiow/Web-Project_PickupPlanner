package pickup.common.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** JSP 의 fmt 태그는 java.time 을 다루지 못해서 화면에 보일 글자로 미리 바꾼다. */
public final class DateText {

	private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

	private DateText() {
	}

	public static String of(LocalDateTime value) {
		return value == null ? "" : value.format(FORMAT);
	}
}
