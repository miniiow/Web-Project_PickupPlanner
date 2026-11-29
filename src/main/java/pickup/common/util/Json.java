package pickup.common.util;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 가져오기에 쓰는 작은 JSON 읽기·쓰기. 외부 라이브러리 없이 쓴다.
 * 읽으면 객체는 Map(LinkedHashMap), 배열은 List, 정수는 Long, 소수는 BigDecimal, 그 밖은 String·Boolean·null 이 된다.
 */
public final class Json {

	private final String text;
	private int pos;

	private Json(String text) {
		this.text = text;
	}

	public static Object parse(String text) {
		Json parser = new Json(text);
		parser.skipSpace();
		if (parser.pos < text.length() && text.charAt(parser.pos) == '﻿') {
			parser.pos++; // BOM
			parser.skipSpace();
		}
		Object value = parser.readValue();
		parser.skipSpace();
		if (parser.pos != text.length()) {
			throw parser.error("JSON 뒤에 남은 글자가 있습니다");
		}
		return value;
	}

	// ------------------------------------------------------------
	// 꺼내기 도우미 (값이 없거나 형식이 다르면 null)
	// ------------------------------------------------------------

	@SuppressWarnings("unchecked")
	public static Map<String, Object> obj(Object value) {
		return value instanceof Map ? (Map<String, Object>) value : null;
	}

	public static Map<String, Object> obj(Map<String, Object> map, String key) {
		return map == null ? null : obj(map.get(key));
	}

	@SuppressWarnings("unchecked")
	public static List<Object> list(Map<String, Object> map, String key) {
		Object value = map == null ? null : map.get(key);
		return value instanceof List ? (List<Object>) value : List.of();
	}

	public static String str(Map<String, Object> map, String key) {
		Object value = map == null ? null : map.get(key);
		return value instanceof String ? (String) value : null;
	}

	public static Long num(Map<String, Object> map, String key) {
		Object value = map == null ? null : map.get(key);
		if (value instanceof Long) {
			return (Long) value;
		}
		if (value instanceof BigDecimal) {
			return ((BigDecimal) value).longValue();
		}
		return null;
	}

	public static BigDecimal dec(Map<String, Object> map, String key) {
		Object value = map == null ? null : map.get(key);
		if (value instanceof BigDecimal) {
			return (BigDecimal) value;
		}
		if (value instanceof Long) {
			return BigDecimal.valueOf((Long) value);
		}
		return null;
	}

	// ------------------------------------------------------------
	// 쓰기
	// ------------------------------------------------------------

	public static String write(Object value) {
		StringBuilder sb = new StringBuilder();
		write(sb, value);
		return sb.toString();
	}

	private static void write(StringBuilder sb, Object value) {
		if (value == null) {
			sb.append("null");
		} else if (value instanceof String s) {
			writeString(sb, s);
		} else if (value instanceof Number || value instanceof Boolean) {
			sb.append(value instanceof BigDecimal b ? b.toPlainString() : value.toString());
		} else if (value instanceof Map<?, ?> map) {
			sb.append('{');
			boolean first = true;
			for (Map.Entry<?, ?> e : map.entrySet()) {
				if (!first) {
					sb.append(',');
				}
				first = false;
				writeString(sb, String.valueOf(e.getKey()));
				sb.append(':');
				write(sb, e.getValue());
			}
			sb.append('}');
		} else if (value instanceof Iterable<?> items) {
			sb.append('[');
			boolean first = true;
			for (Object item : items) {
				if (!first) {
					sb.append(',');
				}
				first = false;
				write(sb, item);
			}
			sb.append(']');
		} else {
			writeString(sb, value.toString());
		}
	}

	private static void writeString(StringBuilder sb, String s) {
		sb.append('"');
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			switch (c) {
				case '"' -> sb.append("\\\"");
				case '\\' -> sb.append("\\\\");
				case '\n' -> sb.append("\\n");
				case '\r' -> sb.append("\\r");
				case '\t' -> sb.append("\\t");
				default -> {
					if (c < 0x20) {
						sb.append(String.format("\\u%04x", (int) c));
					} else {
						sb.append(c);
					}
				}
			}
		}
		sb.append('"');
	}

	// ------------------------------------------------------------
	// 읽기
	// ------------------------------------------------------------

	private Object readValue() {
		if (pos >= text.length()) {
			throw error("값이 없습니다");
		}
		char c = text.charAt(pos);
		return switch (c) {
			case '{' -> readObject();
			case '[' -> readArray();
			case '"' -> readString();
			case 't' -> literal("true", Boolean.TRUE);
			case 'f' -> literal("false", Boolean.FALSE);
			case 'n' -> literal("null", null);
			default -> readNumber();
		};
	}

	private Map<String, Object> readObject() {
		Map<String, Object> map = new LinkedHashMap<>();
		pos++; // {
		skipSpace();
		if (peek() == '}') {
			pos++;
			return map;
		}
		while (true) {
			skipSpace();
			if (peek() != '"') {
				throw error("객체 이름이 와야 합니다");
			}
			String key = readString();
			skipSpace();
			expect(':');
			skipSpace();
			map.put(key, readValue());
			skipSpace();
			char c = next();
			if (c == '}') {
				return map;
			}
			if (c != ',') {
				throw error("',' 또는 '}' 가 와야 합니다");
			}
		}
	}

	private List<Object> readArray() {
		List<Object> list = new ArrayList<>();
		pos++; // [
		skipSpace();
		if (peek() == ']') {
			pos++;
			return list;
		}
		while (true) {
			skipSpace();
			list.add(readValue());
			skipSpace();
			char c = next();
			if (c == ']') {
				return list;
			}
			if (c != ',') {
				throw error("',' 또는 ']' 가 와야 합니다");
			}
		}
	}

	private String readString() {
		pos++; // "
		StringBuilder sb = null;
		int start = pos;
		while (pos < text.length()) {
			char c = text.charAt(pos);
			if (c == '"') {
				String result = sb == null ? text.substring(start, pos) : sb.append(text, start, pos).toString();
				pos++;
				return result;
			}
			if (c == '\\') {
				if (sb == null) {
					sb = new StringBuilder();
				}
				sb.append(text, start, pos);
				pos++;
				char e = next();
				switch (e) {
					case '"', '\\', '/' -> sb.append(e);
					case 'b' -> sb.append('\b');
					case 'f' -> sb.append('\f');
					case 'n' -> sb.append('\n');
					case 'r' -> sb.append('\r');
					case 't' -> sb.append('\t');
					case 'u' -> {
						if (pos + 4 > text.length()) {
							throw error("\\u 뒤에 네 글자가 와야 합니다");
						}
						sb.append((char) Integer.parseInt(text.substring(pos, pos + 4), 16));
						pos += 4;
					}
					default -> throw error("알 수 없는 이스케이프");
				}
				start = pos;
			} else {
				pos++;
			}
		}
		throw error("문자열이 끝나지 않았습니다");
	}

	private Object readNumber() {
		int start = pos;
		boolean decimal = false;
		while (pos < text.length()) {
			char c = text.charAt(pos);
			if ((c >= '0' && c <= '9') || c == '-' || c == '+') {
				pos++;
			} else if (c == '.' || c == 'e' || c == 'E') {
				decimal = true;
				pos++;
			} else {
				break;
			}
		}
		if (start == pos) {
			throw error("알 수 없는 값");
		}
		String token = text.substring(start, pos);
		try {
			if (!decimal) {
				try {
					return Long.valueOf(token);
				} catch (NumberFormatException e) {
					return new BigDecimal(token); // long 보다 큰 정수
				}
			}
			return new BigDecimal(token);
		} catch (NumberFormatException e) {
			throw error("숫자 형식이 잘못되었습니다");
		}
	}

	private Object literal(String word, Object value) {
		if (!text.startsWith(word, pos)) {
			throw error("알 수 없는 값");
		}
		pos += word.length();
		return value;
	}

	private void skipSpace() {
		while (pos < text.length()) {
			char c = text.charAt(pos);
			if (c == ' ' || c == '\n' || c == '\r' || c == '\t') {
				pos++;
			} else {
				break;
			}
		}
	}

	private char peek() {
		return pos < text.length() ? text.charAt(pos) : '\0';
	}

	private char next() {
		if (pos >= text.length()) {
			throw error("JSON 이 중간에 끝났습니다");
		}
		return text.charAt(pos++);
	}

	private void expect(char c) {
		if (next() != c) {
			throw error("'" + c + "' 가 와야 합니다");
		}
	}

	private IllegalArgumentException error(String message) {
		return new IllegalArgumentException("JSON 형식 오류(" + pos + "번째 글자): " + message);
	}
}
