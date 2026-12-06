package pickup.event.admin;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

import pickup.common.web.Inputs;
import pickup.event.ScheduleVO;
import pickup.game.ServerVO;

/**
 * 서버별 일정 입력(start_{서버}, end_{서버}, confirmed_{서버}) 읽기. 이벤트와 패키지 화면이 같이 쓴다.
 * 시작일이 비어 있는 서버는 일정이 없는 것으로 본다.
 */
public final class ScheduleInput {

	/** problem 이 null 이면 schedules 를 쓸 수 있다. */
	public record Result(String problem, Map<Long, ScheduleVO> schedules) {
	}

	private ScheduleInput() {
	}

	public static Result read(HttpServletRequest request, List<ServerVO> servers, boolean endRequired) {
		Map<Long, ScheduleVO> schedules = new LinkedHashMap<>();
		for (ServerVO server : servers) {
			String rawStart = request.getParameter("start_" + server.getId());
			String rawEnd = request.getParameter("end_" + server.getId());
			if (Inputs.isBlank(rawStart) && Inputs.isBlank(rawEnd)) {
				continue;
			}
			LocalDateTime start = Inputs.dateTime(rawStart);
			LocalDateTime end = Inputs.dateTime(rawEnd);
			if (start == null || (end == null && (endRequired || !Inputs.isBlank(rawEnd)))) {
				return new Result(server.getName() + " 일정의 시작과 끝을 확인해 주세요.", schedules);
			}
			if (end != null && end.isBefore(start)) {
				return new Result(server.getName() + " 일정의 시작이 끝보다 늦습니다.", schedules);
			}
			schedules.put(server.getId(), new ScheduleVO(server.getId(), start, end,
					"Y".equals(request.getParameter("confirmed_" + server.getId()))));
		}
		return new Result(null, schedules);
	}
}
