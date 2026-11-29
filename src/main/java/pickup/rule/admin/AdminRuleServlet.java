package pickup.rule.admin;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.game.Game;

/**
 * 확률·천장 규칙 등록·수정(F-45).
 * GET /admin/rules?game= : 목록, ?id= : 수정, ?game=&amp;new=1 : 새 규칙
 * POST action=save | delete
 */
@WebServlet("/admin/rules")
public class AdminRuleServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;

	private final transient RuleService service = new PickupRuleService();
	private final transient BannerService bannerService = new PickupBannerService();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		AdminFlash.moveToRequest(request);
		Long id = Params.toLong(request.getParameter("id"));
		Long gameId = Params.toLong(request.getParameter("game"));
		if (id != null || (gameId != null && request.getParameter("new") != null)) {
			RuleForm form = id != null ? service.loadForm(id) : service.newForm(gameId);
			if (form == null) {
				response.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			showForm(request, response, form);
			return;
		}

		request.setAttribute("pageTitle", "규칙 관리");
		List<Game> games = bannerService.getGames();
		request.setAttribute("games", games);
		if (!games.isEmpty()) {
			Game game = games.stream().filter(g -> gameId != null && g.getId() == gameId).findFirst().orElse(games.get(0));
			request.setAttribute("game", game);
			request.setAttribute("rules", service.getRules(game.getId()));
		}
		request.getRequestDispatcher("/WEB-INF/views/admin/rule-list.jsp").forward(request, response);
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		String action = request.getParameter("action");
		Long id = Params.toLong(request.getParameter("id"));
		Long gameId = Params.toLong(request.getParameter("game"));

		if ("delete".equals(action) && id != null) {
			RuleService.Result result = service.delete(id);
			AdminFlash.set(request, result.message(), !result.ok());
			response.sendRedirect(request.getContextPath() + "/admin/rules?"
					+ (result.ok() ? "game=" + gameId : "id=" + id));
			return;
		}
		if (!"save".equals(action) || gameId == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}

		RuleForm form = service.newForm(gameId);
		form.setId(id);
		form.setName(request.getParameter("name"));
		form.setDescription(request.getParameter("description"));
		form.setActive("Y".equals(request.getParameter("active")));
		form.setPityScope(request.getParameter("pityScope"));
		form.setPityGroupId(Params.toLong(request.getParameter("pityGroupId")));
		form.setNewGroupCode(request.getParameter("newGroupCode"));
		form.setNewGroupName(request.getParameter("newGroupName"));
		form.setPityRarityId(Params.toLong(request.getParameter("pityRarityId")));
		form.setPityStartCount(request.getParameter("pityStartCount"));
		form.setPityStepRate(request.getParameter("pityStepRate"));
		for (RuleForm.RateLine line : form.getRates()) {
			line.setBaseRate(request.getParameter("base_" + line.getRarityId()));
			line.setShareRate(request.getParameter("share_" + line.getRarityId()));
		}
		Integer count = Params.toInt(request.getParameter("gcount"));
		for (int i = 0; count != null && i < Math.min(count, 50); i++) {
			if ("Y".equals(request.getParameter("g" + i + "_remove"))) {
				continue;
			}
			RuleForm.GuaranteeLine g = new RuleForm.GuaranteeLine();
			g.setKind(request.getParameter("g" + i + "_kind"));
			g.setTriggerCount(request.getParameter("g" + i + "_trigger"));
			g.setRarityId(Params.toLong(request.getParameter("g" + i + "_rarity")));
			g.setDistinct("Y".equals(request.getParameter("g" + i + "_distinct")));
			g.setDescription(request.getParameter("g" + i + "_desc"));
			form.getGuarantees().add(g);
		}

		RuleService.Result result = service.save(form);
		if (!result.ok()) {
			request.setAttribute("flash", result.message());
			request.setAttribute("flashError", true);
			showForm(request, response, form);
			return;
		}
		AdminFlash.set(request, result.message(), false);
		response.sendRedirect(request.getContextPath() + "/admin/rules?id=" + result.ruleId());
	}

	private void showForm(HttpServletRequest request, HttpServletResponse response, RuleForm form)
			throws ServletException, IOException {
		service.addEmptyGuaranteeLines(form);
		request.setAttribute("form", form);
		request.setAttribute("rarities", service.getRarities(form.getGameId()));
		request.setAttribute("groups", service.getPityGroups(form.getGameId()));
		request.setAttribute("kinds", service.getKinds());
		request.setAttribute("pageTitle", form.isNew() ? "규칙 등록" : "규칙 수정");
		request.getRequestDispatcher("/WEB-INF/views/admin/rule-edit.jsp").forward(request, response);
	}
}
