package pickup.common.framework;

import java.io.IOException;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 프론트 컨트롤러. *.do 요청을 모두 받아 HandlerMapping 에서 컨트롤러를 찾아 부르고,
 * 컨트롤러가 돌려준 JSP 로 forward 하거나 "redirect:" 주소로 보낸다.
 * <p>
 * 파일 올리기(이미지, 가져오기 파일)도 이 서블릿을 거치므로 multipart 설정을 여기에 둔다.
 * 크기 제한은 가장 큰 가져오기 파일에 맞췄고, 이미지 크기(5MB)는 서비스에서 따로 확인한다.
 */
@WebServlet(urlPatterns = "*.do", loadOnStartup = 1)
@MultipartConfig(fileSizeThreshold = 1024 * 1024, maxFileSize = 80L * 1024 * 1024, maxRequestSize = 420L * 1024 * 1024)
public class DispatcherServlet extends HttpServlet {

	private static final long serialVersionUID = 1L;
	private static final String REDIRECT = "redirect:";

	private transient HandlerMapping mappings;

	@Override
	public void init(ServletConfig config) throws ServletException {
		super.init(config);
		mappings = new HandlerMapping();
	}

	@Override
	protected void service(HttpServletRequest request, HttpServletResponse response)
			throws ServletException, IOException {
		// 컨텍스트 경로를 뺀 요청 주소(예: /banner/list.do). getRequestURI() 에서 contextPath 를 뺀 것과 같지만,
		// 주소 뒤에 ;jsessionid= 가 붙어도 정확히 나온다.
		String uri = request.getServletPath();

		Controller control = mappings.getController(uri);
		if (control == null) {
			response.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}
		// 처리 URI 는 POST 로만 받는다(주소만 열어서 데이터가 바뀌지 않게, 관리자 CSRF 확인도 POST 에서 한다).
		if (mappings.isPostOnly(uri) && !"POST".equals(request.getMethod())) {
			response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
			return;
		}

		String callPage;
		try {
			callPage = control.handleRequest(request, response);
		} catch (RuntimeException | ServletException | IOException e) {
			throw e; // 오류 화면(/error.do)이 원래 예외를 보고 안내한다.
		} catch (Exception e) {
			throw new ServletException(e);
		}

		if (callPage == null || response.isCommitted()) {
			return; // 컨트롤러가 응답을 이미 보냈다.
		}
		if (callPage.startsWith(REDIRECT)) {
			response.sendRedirect(request.getContextPath() + callPage.substring(REDIRECT.length()));
		} else {
			RequestDispatcher dispatcher = request.getRequestDispatcher(callPage);
			dispatcher.forward(request, response);
		}
	}
}
