package pickup.common.db;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.ServletContext;

import pickup.common.web.AppContextListener;

/**
 * DB 연결을 만든다.
 * 접속 정보는 환경 변수(DB_URL, DB_USER, DB_PASSWORD)를 먼저 보고, 없으면 /WEB-INF/db.properties 를 읽는다.
 * Docker 환경은 환경 변수를, 윈도우(Eclipse) 환경은 db.properties 를 쓴다.
 */
public final class DBUtil {

	private static final Logger LOG = Logger.getLogger(DBUtil.class.getName());
	private static final String PROPERTIES_PATH = "/WEB-INF/db.properties";
	private static final String DEFAULT_DRIVER = "oracle.jdbc.OracleDriver";

	private static volatile String url;
	private static volatile String user;
	private static volatile String password;
	private static volatile String initError;

	private DBUtil() {
	}

	/** 애플리케이션이 시작될 때 한 번 호출한다(AppContextListener). */
	public static synchronized void init(ServletContext context) {
		initError = null;
		String driver = DEFAULT_DRIVER;

		String envUrl = System.getenv("DB_URL");
		if (envUrl != null && !envUrl.isBlank()) {
			url = envUrl;
			user = System.getenv("DB_USER");
			password = System.getenv("DB_PASSWORD");
		} else {
			Properties props = new Properties();
			try (InputStream in = context.getResourceAsStream(PROPERTIES_PATH)) {
				if (in == null) {
					initError = PROPERTIES_PATH + " 파일이 없습니다. db.properties.example 을 복사해서 만드세요.";
					LOG.severe(initError);
					return;
				}
				try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
					props.load(reader);
				}
			} catch (IOException e) {
				initError = PROPERTIES_PATH + " 파일을 읽지 못했습니다.";
				LOG.log(Level.SEVERE, initError, e);
				return;
			}
			url = props.getProperty("db.url");
			user = props.getProperty("db.user");
			password = props.getProperty("db.password");
			driver = props.getProperty("db.driver", DEFAULT_DRIVER);
			if (password == null || password.isEmpty()) {
				initError = PROPERTIES_PATH + " 의 db.password 가 비어 있습니다. DB 계정 비밀번호를 넣은 뒤 서버를 다시 시작하세요.";
				LOG.severe(initError);
				return;
			}
		}

		if (url == null || url.isBlank()) {
			initError = "DB 접속 주소(db.url 또는 DB_URL)가 비어 있습니다.";
			LOG.severe(initError);
			return;
		}

		try {
			Class.forName(driver);
		} catch (ClassNotFoundException e) {
			initError = "JDBC 드라이버(" + driver + ")를 찾지 못했습니다. Tomcat 의 lib 폴더에 ojdbc11.jar 가 있는지 확인하세요.";
			LOG.log(Level.SEVERE, initError, e);
		}
	}

	/** DB 설정을 읽을 때 생긴 문제. 없으면 null. 비밀번호 같은 값은 담지 않는다. */
	public static String getInitError() {
		return initError;
	}

	public static Connection getConnection() throws SQLException {
		if (initError != null) {
			throw new SQLException(initError);
		}
		if (url == null) {
			throw new SQLException("DB 설정을 아직 읽지 않았습니다.");
		}
		return DriverManager.getConnection(url, user, password);
	}
}
