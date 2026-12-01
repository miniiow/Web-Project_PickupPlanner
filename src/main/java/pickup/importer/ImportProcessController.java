package pickup.importer;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.framework.Controller;
import pickup.common.web.Params;
import pickup.member.MemberVO;
import pickup.member.security.AdminFilter;

/**
 * 가져오기 처리 컨트롤러의 공통 부분. game 파라미터와 처리한 관리자를 확인해 process 를 부르고
 * 가져오기 화면(/admin/import/list.do)으로 돌려보낸다. 결과 안내는 process 가 AdminFlash 에 둔다.
 */
public abstract class ImportProcessController implements Controller {

	/** 안내 문구는 이 줄 수까지만 보인다 */
	private static final int MAX_MESSAGES = 30;

	protected final ImportService importService = new PickupImportService();

	@Override
	public final String handleRequest(HttpServletRequest request, HttpServletResponse response) throws Exception {
		Long gameId = Params.toLong(request.getParameter("game"));
		if (gameId == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return null;
		}
		MemberVO member = (MemberVO) request.getSession().getAttribute(AdminFilter.LOGIN_MEMBER);
		process(request, gameId, member == null ? null : member.getId());
		return "redirect:/admin/import/list.do?game=" + gameId;
	}

	protected abstract void process(HttpServletRequest request, long gameId, Long memberId)
			throws IOException, ServletException;

	/** all=Y 이면 확인 대기 항목 모두, 아니면 화면에서 고른 항목(item 여러 개) */
	protected List<Long> targetIds(HttpServletRequest request, long gameId) {
		List<Long> ids = new ArrayList<>();
		if ("Y".equals(request.getParameter("all"))) {
			for (ImportDao.ItemRow row : importService.getWaitingItems(gameId)) {
				ids.add(row.id());
			}
			return ids;
		}
		String[] values = request.getParameterValues("item");
		if (values != null) {
			for (String value : values) {
				Long id = Params.toLong(value);
				if (id != null) {
					ids.add(id);
				}
			}
		}
		return ids;
	}

	protected static List<String> limit(List<String> lines) {
		if (lines.size() <= MAX_MESSAGES) {
			return lines;
		}
		List<String> cut = new ArrayList<>(lines.subList(0, MAX_MESSAGES));
		cut.add("… 외 " + (lines.size() - MAX_MESSAGES) + "건");
		return cut;
	}
}
