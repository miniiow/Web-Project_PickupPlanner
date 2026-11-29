package pickup.member;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import pickup.common.db.DBUtil;
import pickup.common.db.DataAccessException;

/** {@link MemberDao} 의 Oracle 구현 */
public class MemberOracleDao implements MemberDao {

	@Override
	public Account findAccount(String loginId) {
		String sql = "SELECT member_id, login_id, name, role, password_hash FROM member WHERE login_id = ?";
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setString(1, loginId);
			try (ResultSet rs = ps.executeQuery()) {
				if (!rs.next()) {
					return null;
				}
				return new Account(new LoginMember(rs.getLong("member_id"), rs.getString("login_id"),
						rs.getString("name"), rs.getString("role")), rs.getString("password_hash"));
			}
		} catch (SQLException e) {
			throw new DataAccessException("회원 조회 실패", e);
		}
	}

}
