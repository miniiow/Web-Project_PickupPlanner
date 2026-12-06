package pickup.common.web;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/** 입력 폼의 수량·날짜를 검사하며 바꾼다(Sec-005). 비었거나 잘못되면 null */
public final class Inputs {

	/** 수량·금액의 위쪽 한계 */
	public static final long MAX_AMOUNT = 1_000_000_000L;

	private Inputs() {
	}

	/** 0 이상 MAX_AMOUNT 이하의 정수 */
	public static Long amount(String value) {
		Long number = Params.toLong(value);
		return number == null || number < 0 || number > MAX_AMOUNT ? null : number;
	}

	public static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	/** yyyy-MM-dd */
	public static LocalDate date(String value) {
		if (isBlank(value)) {
			return null;
		}
		try {
			LocalDate date = LocalDate.parse(value.trim());
			return date.getYear() < 2000 || date.getYear() > 2100 ? null : date;
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	/** datetime-local 입력값(yyyy-MM-dd'T'HH:mm) */
	public static LocalDateTime dateTime(String value) {
		if (isBlank(value)) {
			return null;
		}
		try {
			LocalDateTime time = LocalDateTime.parse(value.trim());
			return time.getYear() < 2000 || time.getYear() > 2100 ? null : time;
		} catch (DateTimeParseException e) {
			return null;
		}
	}
}
