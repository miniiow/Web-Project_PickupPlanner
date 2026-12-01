package pickup.common.web;

import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import pickup.common.db.DBUtil;
import pickup.common.db.DataAccessException;
import pickup.common.framework.Controller;

/** /error.do. web.xml 의 error-page 가 보내는 곳. 오류를 로그에 남기고 사용자에게는 짧은 안내만 보여 준다. */
public class ErrorController implements Controller {

	private static final Logger LOG = Logger.getLogger(ErrorController.class.getName());

	@Override
	public String handleRequest(HttpServletRequest request, HttpServletResponse response) {
		Throwable error = (Throwable) request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
		Integer status = (Integer) request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
		String uri = (String) request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);

		String message;
		if (error != null) {
			LOG.log(Level.SEVERE, "요청 처리 중 오류: " + uri, error);
			if (isDataAccessError(error)) {
				// 설정 문제(파일 없음, 비밀번호 비어 있음, 드라이버 없음)는 무엇을 고칠지 바로 보여 준다.
				String setup = DBUtil.getInitError();
				message = setup != null
						? "DB 설정 문제로 데이터를 불러오지 못했습니다: " + setup
						: "데이터를 불러오지 못했습니다. DB 연결과 설정을 확인해 주세요.";
			} else {
				message = "요청을 처리하는 중 오류가 났습니다.";
			}
		} else if (status != null && status == HttpServletResponse.SC_NOT_FOUND) {
			message = "요청한 페이지를 찾을 수 없습니다.";
		} else if (status != null && status == HttpServletResponse.SC_FORBIDDEN) {
			message = "이 기능을 쓸 권한이 없거나, 화면을 연 지 오래되어 요청이 거절되었습니다. 다시 로그인하거나 화면을 새로 열어 주세요.";
		} else if (status != null && status == HttpServletResponse.SC_METHOD_NOT_ALLOWED) {
			message = "이 주소는 화면의 버튼으로만 처리할 수 있습니다. 화면을 다시 열어 주세요.";
		} else {
			message = "요청을 처리하지 못했습니다.";
		}

		request.setAttribute("errorMessage", message);
		request.setAttribute("pageTitle", "오류");
		return "/WEB-INF/views/common/error.jsp";
	}

	/** 다른 예외에 감싸여 와도 DB 오류인지 찾는다. */
	private static boolean isDataAccessError(Throwable error) {
		for (Throwable t = error; t != null; t = t.getCause()) {
			if (t instanceof DataAccessException) {
				return true;
			}
		}
		return false;
	}
}
