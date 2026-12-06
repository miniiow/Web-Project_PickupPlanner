package pickup.planner;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.common.framework.Controller;
import pickup.common.web.Params;
import pickup.common.web.SiteNotice;
import pickup.member.security.Login;

/** 재화 계획 저장(F-32). POST /planner/saveProcess.do (입력값 + name). 로그인·CSRF 확인은 MemberFilter 가 한다. */
public class PlanSaveController implements Controller {

	private static final Logger LOG = Logger.getLogger(PlanSaveController.class.getName());

	private final PlanDao planDao = new PlanOracleDao();
	private final BannerService bannerService = new PickupBannerService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		Long gameId = Params.toLong(request.getParameter("game"));
		Long bannerId = Params.toLong(request.getParameter("banner"));
		if (gameId == null || bannerId == null
				|| bannerService.getBannerOptions(gameId).stream().noneMatch(b -> b.getId() == bannerId)) {
			SiteNotice.set(request, "저장할 계획이 없습니다. 배너를 고르고 계산한 뒤 저장해 주세요.");
			return "redirect:/planner/form.do";
		}
		PlanInput input = PlanInput.read(request, gameId, bannerId);
		if (input.getProblem() != null) {
			SiteNotice.set(request, input.getProblem());
			return "redirect:/planner/form.do?game=" + gameId + "&banner=" + bannerId;
		}
		try {
			planDao.insert(Login.member(request).getId(), Params.trimToNull(request.getParameter("name"), 100), input);
		} catch (SQLException e) {
			LOG.log(Level.WARNING, "재화 계획 저장 실패", e);
			SiteNotice.set(request, "계획을 저장하지 못했습니다. 다시 계산한 뒤 저장해 주세요.");
			return "redirect:/planner/form.do?" + query(input);
		}
		SiteNotice.set(request, "계획을 저장했습니다.");
		return "redirect:/planner/list.do";
	}

	/** 입력값을 담은 주소의 query 부분 */
	static String query(PlanInput input) {
		StringBuilder query = new StringBuilder();
		input.getParameters().forEach((name, values) -> values.forEach(value -> query
				.append(query.length() == 0 ? "" : "&").append(name).append('=')
				.append(URLEncoder.encode(value, StandardCharsets.UTF_8))));
		return query.toString();
	}
}
