package pickup.common.framework;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 요청 하나(URI 하나)를 처리하는 컨트롤러. 모든 컨트롤러는 이 인터페이스를 구현한다.
 * DispatcherServlet 이 HandlerMapping 에서 URI 로 찾아 부른다.
 */
public interface Controller {

	/**
	 * 요청을 처리하고 다음에 보여 줄 곳을 돌려준다.
	 * <ul>
	 * <li>JSP 경로(예: "/WEB-INF/views/banner/list.jsp"): 그 JSP 로 forward 한다.</li>
	 * <li>"redirect:/주소"(예: "redirect:/banner/list.do"): 컨텍스트 경로를 붙여 sendRedirect 한다.</li>
	 * <li>null: 컨트롤러가 응답을 이미 보냈다(파일 내보내기, sendError 등).</li>
	 * </ul>
	 */
	String handleRequest(HttpServletRequest request, HttpServletResponse response) throws Exception;
}
