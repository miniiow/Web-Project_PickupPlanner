package pickup.importer;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import pickup.banner.BannerService;
import pickup.banner.PickupBannerService;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.game.Game;
import pickup.game.Server;
import pickup.member.LoginMember;
import pickup.member.security.AdminFilter;

/**
 * 게임 데이터 가져오기 화면.
 * GET ?game= : 실행 기록과 확인 대기 목록(F-52)
 * POST action=run (파일을 올리면 F-50, 안 올리면 F-51), apply·applyAll·exclude·excludeAll (F-53)
 */
@WebServlet("/admin/imports")
@MultipartConfig(fileSizeThreshold = 1024 * 1024, maxFileSize = 80L * 1024 * 1024, maxRequestSize = 420L * 1024 * 1024)
public class AdminImportServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final int MAX_MESSAGES = 30;

	private final transient BannerService bannerService = new PickupBannerService();
	private final transient ImportService importService = new PickupImportService();

	@Override
	protected void doGet(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		request.setAttribute("pageTitle", "데이터 가져오기");
		List<Game> games = bannerService.getGames();
		request.setAttribute("games", games);
		if (!games.isEmpty()) {
			Game game = pickGame(games, Params.toLong(request.getParameter("game")));
			Map<Long, String> serverCodes = new HashMap<>();
			for (Server s : bannerService.getServers(game.getId())) {
				serverCodes.put(s.getId(), s.getCode());
			}
			List<ImportItemView> characters = new ArrayList<>();
			List<ImportItemView> banners = new ArrayList<>();
			for (ImportDao.ItemRow row : importService.getWaitingItems(game.getId())) {
				ImportItemView view = new ImportItemView(row, serverCodes);
				(view.isBanner() ? banners : characters).add(view);
			}
			banners.sort((a, b) -> {
				int s = a.getServerCode().compareTo(b.getServerCode());
				return s != 0 ? s : a.getPeriod().compareTo(b.getPeriod());
			});
			request.setAttribute("game", game);
			request.setAttribute("batches", importService.getRecentBatches(game.getId()));
			request.setAttribute("characterItems", characters);
			request.setAttribute("bannerItems", banners);
			request.setAttribute("fileKeys", ImportService.FILE_KEYS);
		}
		AdminFlash.moveToRequest(request);
		request.getRequestDispatcher("/WEB-INF/views/admin/imports.jsp").forward(request, response);
	}

	@Override
	protected void doPost(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		Long gameId = Params.toLong(request.getParameter("game"));
		if (gameId == null) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}
		LoginMember member = (LoginMember) request.getSession().getAttribute(AdminFilter.LOGIN_MEMBER);
		Long memberId = member == null ? null : member.getId();
		String action = request.getParameter("action");

		switch (action == null ? "" : action) {
			case "run" -> {
				Map<String, String> uploads = new LinkedHashMap<>();
				for (String key : ImportService.FILE_KEYS) {
					Part part = request.getPart(key);
					if (part != null && part.getSize() > 0) {
						try (InputStream in = part.getInputStream()) {
							uploads.put(key, new String(in.readAllBytes(), StandardCharsets.UTF_8));
						}
					}
				}
				ImportService.RunResult result = importService.run(getServletContext(), gameId, memberId, uploads);
				List<String> lines = new ArrayList<>();
				lines.add(result.message());
				lines.addAll(result.warnings());
				AdminFlash.set(request, String.join("\n", limit(lines)), !result.ok());
			}
			case "apply", "applyAll" -> {
				List<Long> ids = "applyAll".equals(action) ? allWaiting(gameId) : ids(request);
				if (ids.isEmpty()) {
					AdminFlash.set(request, "반영할 항목을 골라 주세요.", true);
				} else {
					AdminFlash.set(request, String.join("\n", limit(importService.apply(gameId, ids, memberId))), false);
				}
			}
			case "exclude", "excludeAll" -> {
				List<Long> ids = "excludeAll".equals(action) ? allWaiting(gameId) : ids(request);
				int count = importService.exclude(gameId, ids, memberId);
				AdminFlash.set(request, count + "건을 제외했습니다.", count == 0);
			}
			default -> AdminFlash.set(request, "요청 값이 올바르지 않습니다.", true);
		}
		response.sendRedirect(request.getContextPath() + "/admin/imports?game=" + gameId);
	}

	private List<Long> allWaiting(long gameId) {
		List<Long> ids = new ArrayList<>();
		for (ImportDao.ItemRow row : importService.getWaitingItems(gameId)) {
			ids.add(row.id());
		}
		return ids;
	}

	private static List<Long> ids(HttpServletRequest request) {
		List<Long> ids = new ArrayList<>();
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

	private static List<String> limit(List<String> lines) {
		if (lines.size() <= MAX_MESSAGES) {
			return lines;
		}
		List<String> cut = new ArrayList<>(lines.subList(0, MAX_MESSAGES));
		cut.add("… 외 " + (lines.size() - MAX_MESSAGES) + "건");
		return cut;
	}

	private static Game pickGame(List<Game> games, Long id) {
		for (Game game : games) {
			if (id != null && game.getId() == id) {
				return game;
			}
		}
		return games.get(0);
	}
}
