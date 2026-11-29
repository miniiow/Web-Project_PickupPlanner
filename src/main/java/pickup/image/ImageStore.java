package pickup.image;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;

/**
 * 이미지 파일 보관(F-54, Data-005). 게임 이미지는 저작권 때문에 저장소에 올리지 않고 서버의 별도 폴더에 둔다.
 * DB 에는 이 폴더 안의 상대 경로(예: character/12-a1b2c3d4.png)만 저장한다.
 * <p>
 * 폴더 위치: 환경 변수 PICKUP_IMAGE_DIR → 시스템 속성 pickup.imageDir → 사용자 홈의 pickupplanner-images
 */
public final class ImageStore {

	public static final long MAX_BYTES = 5L * 1024 * 1024;
	private static final SecureRandom RANDOM = new SecureRandom();
	private static final Map<String, String> TYPES = Map.of(
			"png", "image/png", "jpg", "image/jpeg", "jpeg", "image/jpeg", "webp", "image/webp", "gif", "image/gif");

	private ImageStore() {
	}

	public static Path baseDir() {
		String dir = System.getenv("PICKUP_IMAGE_DIR");
		if (dir == null || dir.isBlank()) {
			dir = System.getProperty("pickup.imageDir");
		}
		if (dir == null || dir.isBlank()) {
			dir = Path.of(System.getProperty("user.home"), "pickupplanner-images").toString();
		}
		return Path.of(dir).toAbsolutePath().normalize();
	}

	/** 파일 내용으로 형식을 알아낸다. 지원하지 않는 형식이면 null */
	public static String detectExtension(byte[] bytes) {
		if (bytes.length >= 8 && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G') {
			return "png";
		}
		if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
			return "jpg";
		}
		if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
				&& bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
			return "webp";
		}
		if (bytes.length >= 6 && bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8') {
			return "gif";
		}
		return null;
	}

	/**
	 * 저장하고 상대 경로를 돌려준다. 이름은 새로 만들어서 사용자가 보낸 파일 이름은 쓰지 않는다.
	 *
	 * @param folder character, banner, currency, game 중 하나
	 */
	public static String save(String folder, long id, byte[] bytes, String extension) throws IOException {
		if (!folder.matches("[a-z]+")) {
			throw new IllegalArgumentException("folder");
		}
		byte[] random = new byte[4];
		RANDOM.nextBytes(random);
		String relative = folder + "/" + id + "-" + HexFormat.of().formatHex(random) + "." + extension;
		Path target = resolve(relative);
		Files.createDirectories(target.getParent());
		Files.write(target, bytes);
		return relative;
	}

	/** 상대 경로를 폴더 안의 실제 경로로. 폴더 밖을 가리키면 null */
	public static Path resolve(String relative) {
		if (relative == null || relative.isBlank() || relative.contains("..") || relative.startsWith("/")
				|| relative.contains("\\") || relative.contains(":")) {
			return null;
		}
		Path base = baseDir();
		Path path = base.resolve(relative).normalize();
		return path.startsWith(base) ? path : null;
	}

	public static void delete(String relative) {
		Path path = resolve(relative);
		if (path != null) {
			try {
				Files.deleteIfExists(path);
			} catch (IOException e) {
				// 파일이 남아도 DB 에서 위치를 지웠으므로 화면에는 보이지 않는다.
			}
		}
	}

	public static String contentType(String relative) {
		int dot = relative.lastIndexOf('.');
		String ext = dot < 0 ? "" : relative.substring(dot + 1).toLowerCase(Locale.ROOT);
		return TYPES.getOrDefault(ext, "application/octet-stream");
	}
}
