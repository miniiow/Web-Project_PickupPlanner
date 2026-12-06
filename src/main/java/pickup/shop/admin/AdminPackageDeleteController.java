package pickup.shop.admin;

import java.sql.SQLException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.db.DataAccessException;
import pickup.common.framework.Controller;
import pickup.common.web.AdminFlash;
import pickup.common.web.Params;
import pickup.shop.PackageDao;
import pickup.shop.PackageOracleDao;

/** 패키지 지우기. POST /admin/package/delete.do (game, id). 확인은 화면에서 받는다. */
public class AdminPackageDeleteController implements Controller {

	private final PackageDao packageDao = new PackageOracleDao();

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		Long gameId = Params.toLong(request.getParameter("game"));
		Long id = Params.toLong(request.getParameter("id"));
		if (id != null) {
			try {
				AdminFlash.set(request, packageDao.deleteOrDisable(id) ? "패키지를 지웠습니다."
						: "저장한 계획에서 쓰고 있어 지우지 않고 사용 안 함으로 바꿨습니다.", false);
			} catch (SQLException e) {
				throw new DataAccessException("패키지 삭제 실패", e);
			}
		}
		return "redirect:/admin/package/list.do" + (gameId == null ? "" : "?game=" + gameId);
	}
}
