package pickup.member.tool;

import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;

import pickup.member.security.AccountRules;
import pickup.member.security.PasswordHasher;

/**
 * 관리자 계정을 넣는 SQL 을 만든다. 웹에서는 쓰지 않는 개발자용 도구이다.
 * <p>
 * 이클립스: 이 파일을 열고 Run As → Java Application. 콘솔에서 아이디, 이름, 이메일, 비밀번호를 입력한다.
 * 결과는 docs/02_database/관리자_계정.local.sql 에 저장되고, 이 파일은 git 에 올리지 않는다(.gitignore 의 *.local.sql).
 * 만든 SQL 을 SQL Developer 에서 PICKUP 계정으로 실행한다. 같은 아이디가 있으면 비밀번호를 바꾼다.
 * <p>
 * 비밀번호는 화면과 파일 어디에도 그대로 남기지 않고 해시만 남긴다.
 */
public final class AdminAccountTool {

	private static final Path DEFAULT_OUTPUT = Path.of("docs", "02_database", "관리자_계정.local.sql");

	private AdminAccountTool() {
	}

	public static void main(String[] args) throws IOException {
		Path output = args.length > 0 ? Path.of(args[0]) : DEFAULT_OUTPUT;
		Input in = new Input();

		System.out.println("관리자 계정 SQL 만들기");
		String loginId = in.askUntilValid("아이디(영문·숫자 20자 이하): ", AccountRules::checkLoginId);
		String name = in.askUntilValid("이름(50자 이하): ",
				v -> (v == null || v.isBlank() || v.length() > 50) ? "이름은 1~50자로 입력해 주세요." : null);
		String email = in.askUntilValid("이메일: ", AccountRules::checkEmail);

		char[] password;
		while (true) {
			password = in.askPassword("비밀번호: ");
			String problem = AccountRules.checkPassword(password);
			if (problem != null) {
				System.out.println("  " + problem);
				PasswordHasher.clear(password);
				continue;
			}
			char[] again = in.askPassword("비밀번호 확인: ");
			boolean same = Arrays.equals(password, again);
			PasswordHasher.clear(again);
			if (same) {
				break;
			}
			System.out.println("  두 비밀번호가 다릅니다.");
			PasswordHasher.clear(password);
		}
		String hash = PasswordHasher.hash(password);
		PasswordHasher.clear(password);

		String sql = """
				-- 관리자 계정 (%s 에 AdminAccountTool 로 만듦)
				-- 이 파일은 git 에 올리지 않는다. PICKUP 계정으로 실행한다(SQL Developer: F5).
				MERGE INTO member m
				USING (SELECT %s AS login_id FROM dual) s
				   ON (m.login_id = s.login_id)
				 WHEN MATCHED THEN UPDATE SET
				      m.password_hash = %s, m.name = %s, m.email = %s, m.role = 'ADMIN'
				 WHEN NOT MATCHED THEN INSERT (login_id, password_hash, name, email, role)
				      VALUES (%s, %s, %s, %s, 'ADMIN');
				COMMIT;

				SELECT login_id, name, role, created_at FROM member WHERE login_id = %s;
				""".formatted(LocalDateTime.now().withNano(0), quote(loginId),
				quote(hash), quote(name), quote(email),
				quote(loginId), quote(hash), quote(name), quote(email), quote(loginId));

		if (output.getParent() != null) {
			Files.createDirectories(output.getParent());
		}
		Files.writeString(output, sql, StandardCharsets.UTF_8);
		System.out.println("만들었습니다: " + output.toAbsolutePath());
		System.out.println("SQL Developer 에서 PICKUP 계정으로 이 파일을 실행하세요.");
	}

	private static String quote(String value) {
		return "'" + value.replace("'", "''") + "'";
	}

	/** 터미널이면 비밀번호를 화면에 보이지 않게 받고, 이클립스 콘솔처럼 Console 이 없으면 일반 입력으로 받는다. */
	private static final class Input {

		private final Console console = System.console();
		private final BufferedReader reader = new BufferedReader(
				new InputStreamReader(System.in, StandardCharsets.UTF_8));

		String ask(String prompt) throws IOException {
			if (console != null) {
				String line = console.readLine(prompt);
				return line == null ? "" : line.trim();
			}
			System.out.print(prompt);
			String line = reader.readLine();
			return line == null ? "" : line.trim();
		}

		String askUntilValid(String prompt, java.util.function.Function<String, String> check) throws IOException {
			while (true) {
				String value = ask(prompt);
				String problem = check.apply(value);
				if (problem == null) {
					return value;
				}
				System.out.println("  " + problem);
			}
		}

		char[] askPassword(String prompt) throws IOException {
			if (console != null) {
				char[] value = console.readPassword(prompt);
				return value == null ? new char[0] : value;
			}
			System.out.print(prompt + "(이 콘솔에서는 입력한 글자가 보입니다) ");
			String line = reader.readLine();
			return line == null ? new char[0] : line.toCharArray();
		}
	}
}
