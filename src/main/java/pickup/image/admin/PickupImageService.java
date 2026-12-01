package pickup.image.admin;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.ServletContext;

import pickup.banner.admin.BannerAdminDao;
import pickup.banner.admin.BannerAdminOracleDao;
import pickup.common.db.DataAccessException;
import pickup.common.util.Option;
import pickup.common.web.Params;
import pickup.game.GameVO;
import pickup.image.ImageStore;
import pickup.importer.source.SourceConfig;

/** {@link ImageService} 의 기본 구현 */
public class PickupImageService implements ImageService {

	private static final Logger LOG = Logger.getLogger(PickupImageService.class.getName());
	private static final int THREADS = 6;
	private static final HttpClient CLIENT = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(10))
			.followRedirects(HttpClient.Redirect.NORMAL)
			.build();

	private final ImageDao dao = new ImageOracleDao();
	private final BannerAdminDao bannerDao = new BannerAdminOracleDao();

	@Override
	public List<ImageDao.ImageRow> getImages(long gameId) {
		return dao.findImages(gameId);
	}

	@Override
	public List<Option> getBanners(long gameId) {
		return dao.findBanners(gameId);
	}

	@Override
	public List<Option> getCurrencies(long gameId) {
		return dao.findCurrencies(gameId);
	}

	@Override
	public List<String> getCharacterNames(long gameId) {
		return bannerDao.findCharacterNames(gameId);
	}

	@Override
	public int countCharacters(long gameId) {
		return dao.countCharacters(gameId);
	}

	@Override
	public String getImageDir() {
		return ImageStore.baseDir().toString();
	}

	@Override
	public Result upload(long gameId, String type, String idText, String characterName, byte[] bytes) {
		if (!ImageOracleDao.isTarget(type)) {
			return new Result(false, "이미지를 붙일 대상을 골라 주세요.");
		}
		Long id = target(gameId, type, idText, characterName);
		if (id == null) {
			return new Result(false, "character".equals(type)
					? "등록된 캐릭터 중에 '" + characterName + "'이(가) 없거나 같은 이름이 여러 명입니다."
					: "대상을 찾을 수 없습니다.");
		}
		String old = dao.findPath(type, id, gameId);
		if (old == null) {
			return new Result(false, "대상을 찾을 수 없습니다.");
		}
		if (bytes == null || bytes.length == 0) {
			return new Result(false, "이미지 파일을 골라 주세요.");
		}
		if (bytes.length > ImageStore.MAX_BYTES) {
			return new Result(false, "이미지는 5MB 이하만 올릴 수 있습니다.");
		}
		String extension = ImageStore.detectExtension(bytes);
		if (extension == null) {
			return new Result(false, "PNG, JPG, WEBP, GIF 이미지만 올릴 수 있습니다(Sec-005).");
		}
		try {
			String path = ImageStore.save(type, id, bytes, extension);
			dao.updatePath(type, id, gameId, path);
			if (!old.isEmpty()) {
				ImageStore.delete(old);
			}
			return new Result(true, "이미지를 등록했습니다.");
		} catch (IOException e) {
			return new Result(false, "이미지 파일을 저장하지 못했습니다: " + e.getMessage());
		} catch (SQLException e) {
			throw new DataAccessException("이미지 위치 저장 실패", e);
		}
	}

	@Override
	public Result remove(long gameId, String type, long id) {
		if (!ImageOracleDao.isTarget(type)) {
			return new Result(false, "대상이 올바르지 않습니다.");
		}
		String old = dao.findPath(type, id, gameId);
		if (old == null || old.isEmpty()) {
			return new Result(false, "지울 이미지가 없습니다.");
		}
		try {
			dao.updatePath(type, id, gameId, null);
			ImageStore.delete(old);
			return new Result(true, "이미지를 지웠습니다. 화면에는 기본 이미지가 보입니다.");
		} catch (SQLException e) {
			throw new DataAccessException("이미지 위치 삭제 실패", e);
		}
	}

	private Long target(long gameId, String type, String idText, String characterName) {
		return switch (type) {
			case "game" -> gameId;
			case "character" -> {
				if (characterName == null || characterName.isBlank()) {
					yield null;
				}
				List<Long> ids = dao.findCharacterIds(gameId, characterName.trim());
				yield ids.size() == 1 ? ids.get(0) : null;
			}
			default -> Params.toLong(idText);
		};
	}

	@Override
	public List<String> getCharacterImageSources(ServletContext context, GameVO game) {
		try {
			SourceConfig config = SourceConfig.load(context, game.getCode());
			return config == null ? List.of() : config.imageUrls("character");
		} catch (IOException e) {
			return List.of();
		}
	}

	@Override
	public int countCharactersWithImage(long gameId) {
		return dao.countCharactersWithImage(gameId);
	}

	@Override
	public Result importCharacterImages(ServletContext context, GameVO game, boolean onlyMissing, Integer limit) {
		List<String> sources = getCharacterImageSources(context, game);
		if (sources.isEmpty()) {
			return new Result(false, game.getName() + "은(는) 캐릭터 이미지 주소가 설정에 없습니다(image.character.url.1).");
		}
		List<ImageDao.CharacterTarget> targets = dao.findCharacterTargets(game.getId(), onlyMissing);
		if (limit != null && limit > 0 && targets.size() > limit) {
			targets = targets.subList(0, limit);
		}
		if (targets.isEmpty()) {
			return new Result(true, "가져올 캐릭터가 없습니다. 모두 이미지가 있습니다.");
		}

		AtomicInteger saved = new AtomicInteger();
		AtomicInteger notFound = new AtomicInteger();
		AtomicInteger failed = new AtomicInteger();
		ExecutorService pool = Executors.newFixedThreadPool(THREADS);
		try {
			List<Future<?>> futures = new ArrayList<>();
			for (ImageDao.CharacterTarget target : targets) {
				futures.add(pool.submit(() -> {
					byte[] bytes = download(sources, target.externalId());
					if (bytes == null) {
						notFound.incrementAndGet();
						return;
					}
					try {
						String path = ImageStore.save("character", target.id(), bytes, ImageStore.detectExtension(bytes));
						dao.updatePath("character", target.id(), game.getId(), path);
						if (target.path() != null && !target.path().isBlank()) {
							ImageStore.delete(target.path());
						}
						saved.incrementAndGet();
					} catch (IOException | SQLException | RuntimeException e) {
						LOG.log(Level.WARNING, "캐릭터 이미지 저장 실패: " + target.externalId(), e);
						failed.incrementAndGet();
					}
				}));
			}
			for (Future<?> f : futures) {
				try {
					f.get();
				} catch (Exception e) {
					failed.incrementAndGet();
				}
			}
		} finally {
			pool.shutdown();
		}
		String message = String.format("캐릭터 %d명 중 %d명의 이미지를 받았습니다.", targets.size(), saved.get());
		if (notFound.get() > 0) {
			message += " 주소에 이미지가 없는 캐릭터 " + notFound.get() + "명은 기본 이미지로 보입니다.";
		}
		if (failed.get() > 0) {
			message += " 저장에 실패한 " + failed.get() + "명은 서버 로그를 확인해 주세요.";
		}
		return new Result(saved.get() > 0 || failed.get() == 0, message);
	}

	/** 주소 틀을 차례로 시도해 처음 받은 이미지. 이미지가 아니거나 크면 다음 주소로 */
	private static byte[] download(List<String> sources, String externalId) {
		if (externalId == null || !externalId.matches("[A-Za-z0-9_-]+")) {
			return null;
		}
		for (String source : sources) {
			String url = source.replace("{id}", externalId);
			try {
				HttpRequest request = HttpRequest.newBuilder(URI.create(url))
						.timeout(Duration.ofSeconds(20))
						.header("User-Agent", "PickupPlanner-Image")
						.GET().build();
				HttpResponse<InputStream> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofInputStream());
				try (InputStream in = response.body()) {
					if (response.statusCode() != 200) {
						continue;
					}
					byte[] bytes = in.readNBytes((int) ImageStore.MAX_BYTES + 1);
					if (bytes.length <= ImageStore.MAX_BYTES && ImageStore.detectExtension(bytes) != null) {
						return bytes;
					}
				}
			} catch (IOException | IllegalArgumentException e) {
				// 다음 주소를 시도한다.
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return null;
			}
		}
		return null;
	}
}
