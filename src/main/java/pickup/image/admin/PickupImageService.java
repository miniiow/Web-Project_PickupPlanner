package pickup.image.admin;

import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.function.Predicate;

import javax.imageio.ImageIO;

import jakarta.servlet.ServletContext;

import pickup.banner.admin.BannerAdminDao;
import pickup.banner.admin.BannerAdminOracleDao;
import pickup.common.db.DataAccessException;
import pickup.common.util.Option;
import pickup.common.web.Params;
import pickup.game.GameVO;
import pickup.image.ImageStore;
import pickup.image.source.BannerArtSource;
import pickup.image.source.KrNoticeArtSource;
import pickup.image.source.PrtsArtSource;
import pickup.importer.source.SourceConfig;

/** {@link ImageService} 의 기본 구현 */
public class PickupImageService implements ImageService {

	private static final Logger LOG = Logger.getLogger(PickupImageService.class.getName());
	private static final int THREADS = 6;
	/** 배너 그림은 이 폭으로 줄여 저장한다. */
	private static final int BANNER_WIDTH = 720;
	/** 배너 공지 그림의 폴더. 직접 올린 것(banner)과 구분해 둔다. */
	private static final String KR_FOLDER = "bannerkr";
	private static final String CN_FOLDER = "bannercn";
	private static final HttpClient CLIENT = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(10))
			.followRedirects(HttpClient.Redirect.NORMAL)
			.build();

	private final ImageDao dao = new ImageOracleDao();
	private final BannerAdminDao bannerDao = new BannerAdminOracleDao();
	private final BannerArtSource krArt = new KrNoticeArtSource();
	private final BannerArtSource cnArt = new PrtsArtSource();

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
	public List<String> getImageSources(ServletContext context, GameVO game, String type) {
		SourceConfig config = config(context, game);
		return config == null ? List.of() : config.imageUrls(type);
	}

	private static SourceConfig config(ServletContext context, GameVO game) {
		try {
			return SourceConfig.load(context, game.getCode());
		} catch (IOException e) {
			return null;
		}
	}

	@Override
	public int countCharactersWithImage(long gameId) {
		return dao.countCharactersWithImage(gameId);
	}

	@Override
	public Result importCharacterImages(ServletContext context, GameVO game, boolean onlyMissing, Integer limit) {
		return importImages(context, game, "character", onlyMissing, limit);
	}

	@Override
	public Result importCurrencyImages(ServletContext context, GameVO game, boolean onlyMissing) {
		return importImages(context, game, "currency", onlyMissing, null);
	}

	@Override
	public boolean hasBannerArtSource(ServletContext context, GameVO game) {
		SourceConfig config = config(context, game);
		return config != null && (krArt.isConfigured(config) || cnArt.isConfigured(config));
	}

	@Override
	public Result importBannerImages(ServletContext context, GameVO game) {
		SourceConfig config = config(context, game);
		if (!hasBannerArtSource(context, game)) {
			return new Result(false, game.getName() + "은(는) 배너 공지 그림 주소가 설정에 없습니다.");
		}
		List<ImageDao.BannerRow> rows = dao.findBannerSchedules(game.getId());
		Map<Long, String> paths = new HashMap<>();
		rows.forEach(r -> paths.put(r.schedule().bannerId(), r.path() == null ? "" : r.path()));
		List<String> problems = new ArrayList<>();

		// 한국 공지: 그림이 없거나 중국판을 쓰는 배너
		int korean = fetchArt(config, game.getId(), krArt, KR_FOLDER,
				rows, path -> path.isEmpty() || path.startsWith(CN_FOLDER + "/"), paths, problems, "한국 서버 공지");
		// 중국 공지: 아직 그림이 없는 배너
		int chinese = fetchArt(config, game.getId(), cnArt, CN_FOLDER,
				rows, String::isEmpty, paths, problems, "중국 서버 공지");

		long none = paths.values().stream().filter(String::isEmpty).count();
		String message = String.format("한국 서버 공지 %d개, 중국 서버 공지 %d개를 새로 받았습니다. 그림이 없는 배너 %d개는 픽업 캐릭터로 보입니다.",
				korean, chinese, none);
		if (!problems.isEmpty()) {
			message += " " + String.join(" ", problems);
		}
		return new Result(problems.isEmpty() || korean + chinese > 0, message);
	}

	private int fetchArt(SourceConfig config, long gameId, BannerArtSource source, String folder,
			List<ImageDao.BannerRow> rows, Predicate<String> wanted, Map<Long, String> paths, List<String> problems,
			String label) {
		if (!source.isConfigured(config)) {
			return 0;
		}
		List<BannerArtSource.Schedule> schedules = rows.stream().map(ImageDao.BannerRow::schedule)
				.filter(s -> wanted.test(paths.get(s.bannerId()))).toList();
		Map<Long, String> urls;
		try {
			urls = source.findUrls(config, schedules);
		} catch (IOException | IllegalArgumentException e) {
			LOG.log(Level.WARNING, label + " 읽기 실패", e);
			problems.add(label + "를 읽지 못했습니다.");
			return 0;
		}
		int saved = 0;
		for (Map.Entry<Long, String> e : urls.entrySet()) {
			long bannerId = e.getKey();
			byte[] bytes = fetch(List.of("{id}"), e.getValue());
			if (bytes == null) {
				continue;
			}
			try {
				byte[] small = shrink(bytes, BANNER_WIDTH);
				String path = ImageStore.save(folder, bannerId, small, ImageStore.detectExtension(small));
				dao.updatePath("banner", bannerId, gameId, path);
				String old = paths.put(bannerId, path);
				if (old != null && !old.isEmpty()) {
					ImageStore.delete(old);
				}
				saved++;
			} catch (IOException | SQLException | RuntimeException ex) {
				LOG.log(Level.WARNING, "배너 이미지 저장 실패: " + bannerId, ex);
				problems.add("배너 " + bannerId + " 저장에 실패했습니다.");
			}
		}
		return saved;
	}

	/** 폭이 width 보다 크면 줄인다. 투명한 부분이 있으면 PNG, 없으면 JPG. 읽지 못하는 형식은 그대로 */
	private static byte[] shrink(byte[] bytes, int width) throws IOException {
		BufferedImage source = ImageIO.read(new ByteArrayInputStream(bytes));
		if (source == null || source.getWidth() <= width) {
			return bytes;
		}
		boolean alpha = source.getColorModel().hasAlpha();
		int height = Math.max(1, Math.round((float) source.getHeight() * width / source.getWidth()));
		BufferedImage target = new BufferedImage(width, height,
				alpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
		Graphics2D g = target.createGraphics();
		g.drawImage(source.getScaledInstance(width, height, Image.SCALE_SMOOTH), 0, 0, null);
		g.dispose();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(target, alpha ? "png" : "jpg", out);
		return out.toByteArray();
	}

	private Result importImages(ServletContext context, GameVO game, String type, boolean onlyMissing,
			Integer limit) {
		boolean character = "character".equals(type);
		String label = character ? "캐릭터" : "재화";
		String unit = character ? "명" : "개";
		SourceConfig config = config(context, game);
		List<String> sources = config == null ? List.of() : config.imageUrls(type);
		if (sources.isEmpty()) {
			return new Result(false,
					game.getName() + "은(는) " + label + " 이미지 주소가 설정에 없습니다(image." + type + ".url.1).");
		}
		List<ImageDao.ImportTarget> targets = dao.findImportTargets(type, game.getId(), onlyMissing);
		if (limit != null && limit > 0 && targets.size() > limit) {
			targets = targets.subList(0, limit);
		}
		if (targets.isEmpty()) {
			return new Result(true, "가져올 " + label + "가 없습니다. 모두 이미지가 있습니다.");
		}

		AtomicInteger saved = new AtomicInteger();
		AtomicInteger notFound = new AtomicInteger();
		AtomicInteger failed = new AtomicInteger();
		ExecutorService pool = Executors.newFixedThreadPool(THREADS);
		try {
			List<Future<?>> futures = new ArrayList<>();
			for (ImageDao.ImportTarget target : targets) {
				futures.add(pool.submit(() -> {
					byte[] bytes = download(sources, config.imageFile(type, target.externalId()));
					if (bytes == null) {
						notFound.incrementAndGet();
						return;
					}
					try {
						String path = ImageStore.save(type, target.id(), bytes, ImageStore.detectExtension(bytes));
						dao.updatePath(type, target.id(), game.getId(), path);
						if (target.path() != null && !target.path().isBlank()) {
							ImageStore.delete(target.path());
						}
						saved.incrementAndGet();
					} catch (IOException | SQLException | RuntimeException e) {
						LOG.log(Level.WARNING, label + " 이미지 저장 실패: " + target.externalId(), e);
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
		String message = String.format("%s %d%s 중 %d%s의 이미지를 받았습니다.", label, targets.size(), unit, saved.get(), unit);
		if (notFound.get() > 0) {
			message += " 주소에 이미지가 없는 " + label + " " + notFound.get() + unit + "은(는) 이미지 없이 이름만 보이거나 기본 이미지로 보입니다.";
		}
		if (failed.get() > 0) {
			message += " 저장에 실패한 " + failed.get() + unit + "은(는) 서버 로그를 확인해 주세요.";
		}
		return new Result(saved.get() > 0 || failed.get() == 0, message);
	}

	/** 주소 틀을 차례로 시도해 처음 받은 이미지. 이미지가 아니거나 크면 다음 주소로 */
	private static byte[] download(List<String> sources, String fileName) {
		if (fileName == null || !fileName.matches("[A-Za-z0-9_-]+")) {
			return null;
		}
		return fetch(sources, fileName);
	}

	/** {id} 자리에 value 를 넣은 주소를 차례로 받는다. value 는 호출한 쪽에서 확인한 값이어야 한다. */
	private static byte[] fetch(List<String> sources, String value) {
		for (String source : sources) {
			String url = source.replace("{id}", value);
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
