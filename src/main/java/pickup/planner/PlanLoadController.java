package pickup.planner;

import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.banner.BannerOptionVO;
import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.common.framework.Controller;
import pickup.common.web.Params;
import pickup.common.web.SiteNotice;
import pickup.member.security.Login;

/** 저장한 계획 불러오기(F-34). GET /planner/load.do?id= → 저장한 입력값으로 플래너를 다시 계산한다. */
public class PlanLoadController implements Controller {

	private final PlanDao planDao = new PlanOracleDao();
	private final BannerService bannerService = new PickupBannerService();
	private final PlannerService plannerService = new PickupPlannerService();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		Long id = Params.toLong(request.getParameter("id"));
		PlanInput input = id == null ? null : planDao.find(Login.member(request).getId(), id);
		if (input == null) {
			SiteNotice.set(request, "없거나 접근할 수 없는 계획입니다.");
			return "redirect:/planner/list.do";
		}
		BannerOptionVO banner = bannerService.getBannerOptions(input.getGameId()).stream()
				.filter(b -> b.getId() == input.getBannerId()).findFirst().orElse(null);
		if (banner == null) {
			SiteNotice.set(request, "저장한 목표 배너가 더 이상 없어 불러올 수 없습니다. 배너를 다시 골라 주세요.");
			return "redirect:/planner/form.do?game=" + input.getGameId();
		}
		// 이제 고를 수 없는 패키지·판매 구간은 알려 준다.
		PlannerService.Choices choices = plannerService.getChoices(input, banner);
		List<String> missing = new ArrayList<>();
		if (input.getPackageQuantities().keySet().stream()
				.anyMatch(p -> choices.packages().stream().noneMatch(c -> c.pack().getId().equals(p)))) {
			missing.add("패키지");
		}
		if (input.getProductQuantities().keySet().stream()
				.anyMatch(p -> choices.products().stream().noneMatch(c -> c.getId().equals(p)))) {
			missing.add("오리지늄 판매 구간");
		}
		if (!missing.isEmpty()) {
			SiteNotice.set(request, "저장한 " + String.join("·", missing) + " 중 지금은 고를 수 없는 것이 있어 뺐습니다.");
		}
		return "redirect:/planner/form.do?" + PlanSaveController.query(input);
	}
}
