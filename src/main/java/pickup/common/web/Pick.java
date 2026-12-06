package pickup.common.web;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;

/** 여러 개 고르는 파라미터(체크 상자) 읽기 */
public final class Pick {

	private Pick() {
	}

	/** 숫자가 아닌 값은 버린다. 없으면 빈 집합 */
	public static Set<Long> ids(HttpServletRequest request, String name) {
		String[] values = request.getParameterValues(name);
		if (values == null) {
			return new HashSet<>();
		}
		Set<Long> ids = new LinkedHashSet<>();
		for (String value : values) {
			Long id = Params.toLong(value);
			if (id != null) {
				ids.add(id);
			}
		}
		return ids;
	}
}
