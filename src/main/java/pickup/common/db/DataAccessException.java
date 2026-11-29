package pickup.common.db;

/** DAO 에서 생긴 SQLException 을 감싼다. 서블릿까지 올라가면 오류 화면(/error)에서 처리한다. */
public class DataAccessException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public DataAccessException(String message, Throwable cause) {
		super(message, cause);
	}
}
