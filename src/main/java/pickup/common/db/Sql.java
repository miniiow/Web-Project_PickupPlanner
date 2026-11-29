package pickup.common.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/** 짧은 조회·저장을 줄여 쓰는 도우미. 관리자 설정 화면처럼 단순한 표에 쓴다. */
public final class Sql {

	@FunctionalInterface
	public interface RowMapper<T> {
		T map(ResultSet rs) throws SQLException;
	}

	private Sql() {
	}

	public static <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
		List<T> list = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bind(ps, params);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					list.add(mapper.map(rs));
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("조회 실패", e);
		}
		return list;
	}

	/** 바뀐 행 수. 제약 조건 위반은 SQLException 그대로 던져서 서비스가 안내 문구를 고르게 한다. */
	public static int update(String sql, Object... params) throws SQLException {
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bind(ps, params);
			return ps.executeUpdate();
		}
	}

	public static int update(Connection conn, String sql, Object... params) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement(sql)) {
			bind(ps, params);
			return ps.executeUpdate();
		}
	}

	/** INSERT 후 새 ID */
	public static long insert(Connection conn, String sql, String idColumn, Object... params) throws SQLException {
		try (PreparedStatement ps = conn.prepareStatement(sql, new String[] { idColumn })) {
			bind(ps, params);
			ps.executeUpdate();
			try (ResultSet keys = ps.getGeneratedKeys()) {
				keys.next();
				return keys.getLong(1);
			}
		}
	}

	public static void bind(PreparedStatement ps, Object... params) throws SQLException {
		for (int i = 0; i < params.length; i++) {
			Object p = params[i];
			if (p == null) {
				ps.setNull(i + 1, Types.VARCHAR);
			} else if (p instanceof Boolean b) {
				ps.setString(i + 1, b ? "Y" : "N");
			} else {
				ps.setObject(i + 1, p);
			}
		}
	}

	/** Oracle 제약 조건 오류를 관리자가 알아볼 문구로 바꾼다. 모르는 오류는 null */
	public static String constraintMessage(SQLException e) {
		return switch (e.getErrorCode()) {
			case 1 -> "같은 값(코드, 순서 등)이 이미 있습니다.";
			case 2292 -> "다른 데이터(배너, 캐릭터, 규칙 등)에서 쓰고 있어서 지울 수 없습니다. 사용하지 않음으로 바꿔 주세요.";
			case 2291 -> "고른 값이 올바르지 않습니다.";
			case 2290 -> "입력한 값이 규칙(범위)에 맞지 않습니다.";
			default -> null;
		};
	}

	public static Long nullableLong(ResultSet rs, String column) throws SQLException {
		long value = rs.getLong(column);
		return rs.wasNull() ? null : value;
	}

	public static Integer nullableInt(ResultSet rs, String column) throws SQLException {
		int value = rs.getInt(column);
		return rs.wasNull() ? null : value;
	}
}
