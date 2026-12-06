package pickup.member;

import java.sql.SQLException;
import java.util.List;

import pickup.common.db.DataAccessException;
import pickup.common.db.Sql;

/** {@link MemberDao} 의 Oracle 구현 */
public class MemberOracleDao implements MemberDao {

	/** ORA-00001: UNIQUE 제약 위반 */
	private static final int DUPLICATE = 1;
	private static final String ROLE_MEMBER = "MEMBER";

	@Override
	public Account findAccount(String loginId) {
		List<Account> rows = Sql.query(
				"SELECT member_id, login_id, name, role, password_hash FROM member WHERE login_id = ?",
				rs -> new Account(new MemberVO(rs.getLong("member_id"), rs.getString("login_id"),
						rs.getString("name"), rs.getString("role")), rs.getString("password_hash")),
				loginId);
		return rows.isEmpty() ? null : rows.get(0);
	}

	@Override
	public boolean insert(String loginId, String passwordHash, String name, String email) {
		try {
			Sql.update("INSERT INTO member (login_id, password_hash, name, email, role) VALUES (?, ?, ?, ?, ?)",
					loginId, passwordHash, name, email, ROLE_MEMBER);
			return true;
		} catch (SQLException e) {
			if (e.getErrorCode() == DUPLICATE) {
				return false;
			}
			throw new DataAccessException("회원 저장 실패", e);
		}
	}

	@Override
	public MemberProfileVO findProfile(long memberId) {
		List<MemberProfileVO> rows = Sql.query("SELECT login_id, name, email FROM member WHERE member_id = ?",
				rs -> new MemberProfileVO(rs.getString(1), rs.getString(2), rs.getString(3)), memberId);
		return rows.isEmpty() ? null : rows.get(0);
	}

	@Override
	public String findPasswordHash(long memberId) {
		List<String> rows = Sql.query("SELECT password_hash FROM member WHERE member_id = ?", rs -> rs.getString(1),
				memberId);
		return rows.isEmpty() ? null : rows.get(0);
	}

	@Override
	public void update(long memberId, String name, String email, String passwordHash) {
		try {
			if (passwordHash == null) {
				Sql.update("UPDATE member SET name = ?, email = ? WHERE member_id = ?", name, email, memberId);
			} else {
				Sql.update("UPDATE member SET name = ?, email = ?, password_hash = ? WHERE member_id = ?", name, email,
						passwordHash, memberId);
			}
		} catch (SQLException e) {
			throw new DataAccessException("회원 수정 실패", e);
		}
	}

	@Override
	public void delete(long memberId) {
		try {
			Sql.update("DELETE FROM member WHERE member_id = ? AND role = ?", memberId, ROLE_MEMBER);
		} catch (SQLException e) {
			throw new DataAccessException("회원 삭제 실패", e);
		}
	}
}
