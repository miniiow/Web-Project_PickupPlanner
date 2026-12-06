package pickup.common.web;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import pickup.common.db.DBUtil;

/** 애플리케이션이 시작될 때 요청·응답 인코딩을 정하고 DB 설정을 읽는다. */
@WebListener
public class AppContextListener implements ServletContextListener {

	@Override
	public void contextInitialized(ServletContextEvent event) {
		// web.xml 의 *-character-encoding 요소는 이클립스가 읽지 못해 여기서 정한다. 필터보다 먼저 적용된다.
		event.getServletContext().setRequestCharacterEncoding("UTF-8");
		event.getServletContext().setResponseCharacterEncoding("UTF-8");
		DBUtil.init(event.getServletContext());
	}
}
