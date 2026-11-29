package pickup.common.web;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import pickup.common.db.DBUtil;

/** 애플리케이션이 시작될 때 DB 설정을 읽는다. */
@WebListener
public class AppContextListener implements ServletContextListener {

	@Override
	public void contextInitialized(ServletContextEvent event) {
		DBUtil.init(event.getServletContext());
	}
}
