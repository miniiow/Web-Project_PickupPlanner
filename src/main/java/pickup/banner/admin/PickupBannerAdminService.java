package pickup.banner.admin;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import pickup.banner.BannerDao;
import pickup.banner.BannerOracleDao;
import pickup.banner.BannerTypeVO;
import pickup.banner.character.CharacterVO;
import pickup.common.db.DataAccessException;
import pickup.common.util.Option;
import pickup.common.util.PageResult;
import pickup.game.GameDao;
import pickup.game.GameOracleDao;
import pickup.game.ServerVO;

/** {@link BannerAdminService} 의 기본 구현 */
public class PickupBannerAdminService implements BannerAdminService {

	private static final BigDecimal MAX_WEIGHT = BigDecimal.valueOf(100);

	private final GameDao gameDao = new GameOracleDao();
	private final BannerDao bannerDao = new BannerOracleDao();
	private final BannerAdminDao adminDao = new BannerAdminOracleDao();

	// ------------------------------------------------------------
	// 목록
	// ------------------------------------------------------------

	@Override
	public PageResult<AdminBannerVO> searchBanners(long gameId, String status, String keyword, int page) {
		List<ServerVO> servers = gameDao.findServers(gameId);
		long baseServerId = servers.isEmpty() ? -1 : servers.get(0).getId();
		int total = adminDao.countBanners(gameId, status, keyword);
		int lastPage = total == 0 ? 1 : (total + PAGE_SIZE - 1) / PAGE_SIZE;
		int current = Math.min(Math.max(1, page), lastPage);
		return new PageResult<>(adminDao.findBanners(gameId, baseServerId, status, keyword,
				(current - 1) * PAGE_SIZE, PAGE_SIZE), current, PAGE_SIZE, total);
	}

	// ------------------------------------------------------------
	// 배너 등록·수정 (F-43)
	// ------------------------------------------------------------

	@Override
	public BannerForm newForm(long gameId) {
		BannerForm form = new BannerForm();
		form.setGameId(gameId);
		for (ServerVO server : gameDao.findServers(gameId)) {
			form.getSchedules().add(new ScheduleForm(server.getId(), server.getName(), server.isBase()));
		}
		return form;
	}

	@Override
	public BannerForm loadForm(long bannerId) {
		Long gameId = adminDao.findGameId(bannerId);
		if (gameId == null) {
			return null;
		}
		BannerForm form = newForm(gameId);
		return adminDao.loadForm(bannerId, form) ? form : null;
	}

	@Override
	public List<BannerTypeVO> getTypes(long gameId) {
		return gameDao.findBannerTypes(gameId);
	}

	@Override
	public List<Option> getRules(long gameId) {
		return adminDao.findRules(gameId);
	}

	@Override
	public Result saveBanner(BannerForm form) {
		if (!form.isNew()) {
			Long gameId = adminDao.findGameId(form.getId());
			if (gameId == null || gameId != form.getGameId()) {
				return Result.fail("수정할 배너를 찾을 수 없습니다.");
			}
		}
		if (form.getName().isEmpty() || form.getName().length() > 200) {
			return Result.fail("배너 이름은 1~200자로 입력해 주세요.");
		}
		if (form.getNote().length() > 1000) {
			return Result.fail("비고는 1000자 이하로 입력해 주세요.");
		}
		if (form.getTypeId() == null
				|| getTypes(form.getGameId()).stream().noneMatch(t -> t.getId() == form.getTypeId())) {
			return Result.fail("배너 종류를 골라 주세요.");
		}
		if (form.getRuleId() == null
				|| getRules(form.getGameId()).stream().noneMatch(r -> r.getId() == form.getRuleId())) {
			return Result.fail("적용할 규칙을 골라 주세요.");
		}
		if (form.getStatus() == null || !BannerForm.STATUSES.contains(form.getStatus())) {
			return Result.fail("상태 값이 올바르지 않습니다.");
		}

		List<LocalDateTime> starts = new ArrayList<>();
		List<LocalDateTime> ends = new ArrayList<>();
		int filled = 0;
		for (ScheduleForm s : form.getSchedules()) {
			if (!s.isFilled()) {
				starts.add(null);
				ends.add(null);
				continue;
			}
			filled++;
			LocalDateTime start = parse(s.getStart());
			LocalDateTime end = parse(s.getEnd());
			if (start == null || end == null) {
				return Result.fail(s.getServerName() + " 일정의 시작과 종료를 모두 입력해 주세요.");
			}
			if (start.isAfter(end)) {
				return Result.fail(s.getServerName() + " 일정의 시작이 종료보다 늦습니다.");
			}
			if (s.getExternalId().length() > 100) {
				return Result.fail(s.getServerName() + " 배너 ID는 100자 이하로 입력해 주세요.");
			}
			starts.add(start);
			ends.add(end);
		}
		if (filled == 0) {
			return Result.fail("서버 일정을 하나 이상 입력해 주세요.");
		}

		try {
			long id = adminDao.saveBanner(form, starts, ends);
			return new Result(true, form.isNew() ? "배너를 등록했습니다." : "배너를 수정했습니다.", id);
		} catch (SQLIntegrityConstraintViolationException e) {
			return Result.fail("같은 서버에 같은 배너 ID가 이미 있습니다.");
		} catch (SQLException e) {
			throw new DataAccessException("배너 저장 실패", e);
		}
	}

	private static LocalDateTime parse(String value) {
		if (value == null || value.isEmpty()) {
			return null;
		}
		try {
			return LocalDateTime.parse(value); // datetime-local: yyyy-MM-ddTHH:mm(:ss)
		} catch (DateTimeParseException e) {
			return null;
		}
	}

	// ------------------------------------------------------------
	// 픽업 (F-44)
	// ------------------------------------------------------------

	@Override
	public List<CharacterVO> getPickups(long bannerId) {
		return adminDao.findPickups(bannerId);
	}

	@Override
	public List<String> getCharacterNames(long gameId) {
		return adminDao.findCharacterNames(gameId);
	}

	@Override
	public Result addPickup(long bannerId, String characterName, BigDecimal weight, Integer sortOrder) {
		Long gameId = adminDao.findGameId(bannerId);
		if (gameId == null) {
			return Result.fail("배너를 찾을 수 없습니다.");
		}
		String weightProblem = checkWeight(weight);
		if (weightProblem != null) {
			return Result.fail(weightProblem);
		}
		Long characterId = findCharacter(gameId, characterName);
		if (characterId == null) {
			return Result.fail("등록된 캐릭터 중에 '" + characterName + "'이(가) 없거나 같은 이름이 여러 명입니다.");
		}
		try {
			adminDao.addPickup(bannerId, characterId, weight, sortOrder == null ? 0 : sortOrder);
			int added = adminDao.addPickupsToAvail(bannerId);
			return new Result(true, "픽업을 추가했습니다." + (added > 0 ? " 출현 목록에도 넣었습니다." : ""), bannerId);
		} catch (SQLIntegrityConstraintViolationException e) {
			return Result.fail("이미 픽업으로 등록된 캐릭터입니다.");
		} catch (SQLException e) {
			throw new DataAccessException("픽업 추가 실패", e);
		}
	}

	@Override
	public Result updatePickup(long bannerId, long characterId, BigDecimal weight, Integer sortOrder) {
		String weightProblem = checkWeight(weight);
		if (weightProblem != null) {
			return Result.fail(weightProblem);
		}
		try {
			int count = adminDao.updatePickup(bannerId, characterId, weight, sortOrder == null ? 0 : sortOrder);
			return count > 0 ? new Result(true, "픽업을 수정했습니다.", bannerId) : Result.fail("픽업을 찾을 수 없습니다.");
		} catch (SQLException e) {
			throw new DataAccessException("픽업 수정 실패", e);
		}
	}

	@Override
	public Result removePickup(long bannerId, long characterId) {
		try {
			int count = adminDao.removePickup(bannerId, characterId);
			return count > 0 ? new Result(true, "픽업에서 뺐습니다. 출현 목록에는 남아 있습니다.", bannerId)
					: Result.fail("픽업을 찾을 수 없습니다.");
		} catch (SQLException e) {
			throw new DataAccessException("픽업 삭제 실패", e);
		}
	}

	/** 픽업 몫을 나누는 비율. 0 보다 크고 100 이하(F-44, DB CHECK weight > 0) */
	private static String checkWeight(BigDecimal weight) {
		if (weight == null || weight.signum() <= 0 || weight.compareTo(MAX_WEIGHT) > 0 || weight.scale() > 2) {
			return "픽업 비율은 0보다 크고 100 이하인 숫자(소수 둘째 자리까지)로 입력해 주세요.";
		}
		return null;
	}

	// ------------------------------------------------------------
	// 출현 목록 (F-61)
	// ------------------------------------------------------------

	@Override
	public List<CharacterVO> getAvail(long bannerId) {
		return bannerDao.findAvailCharacters(bannerId);
	}

	@Override
	public List<Option> getCopySources(long gameId, long exceptBannerId) {
		List<Option> list = new ArrayList<>();
		for (Option option : adminDao.findBannersWithAvail(gameId)) {
			if (option.getId() != exceptBannerId) {
				list.add(option);
			}
		}
		return list;
	}

	@Override
	public Result addAvail(long bannerId, String characterName) {
		Long gameId = adminDao.findGameId(bannerId);
		if (gameId == null) {
			return Result.fail("배너를 찾을 수 없습니다.");
		}
		Long characterId = findCharacter(gameId, characterName);
		if (characterId == null) {
			return Result.fail("등록된 캐릭터 중에 '" + characterName + "'이(가) 없거나 같은 이름이 여러 명입니다.");
		}
		try {
			int added = adminDao.addAvail(bannerId, characterId);
			int pickups = adminDao.addPickupsToAvail(bannerId);
			String message = added > 0 ? "출현 목록에 넣었습니다." : "이미 출현 목록에 있습니다.";
			return new Result(true, message + (pickups > 0 ? " 픽업 캐릭터 " + pickups + "명도 함께 넣었습니다." : ""),
					bannerId);
		} catch (SQLException e) {
			throw new DataAccessException("출현 목록 추가 실패", e);
		}
	}

	@Override
	public Result removeAvail(long bannerId, List<Long> characterIds) {
		if (characterIds.isEmpty()) {
			return Result.fail("뺄 캐릭터를 골라 주세요.");
		}
		int removed = 0;
		int skipped = 0;
		try {
			for (long id : characterIds) {
				if (adminDao.isPickup(bannerId, id)) {
					skipped++;
				} else {
					removed += adminDao.removeAvail(bannerId, id);
				}
			}
		} catch (SQLException e) {
			throw new DataAccessException("출현 목록 삭제 실패", e);
		}
		return new Result(true, removed + "명을 뺐습니다."
				+ (skipped > 0 ? " 픽업 캐릭터 " + skipped + "명은 빼지 않았습니다(픽업에서 먼저 빼 주세요)." : ""), bannerId);
	}

	@Override
	public Result clearAvail(long bannerId) {
		try {
			adminDao.clearAvail(bannerId);
			return new Result(true, "출현 목록을 모두 지웠습니다. 이제 이 배너는 배너 종류의 기본 출현 풀을 씁니다.", bannerId);
		} catch (SQLException e) {
			throw new DataAccessException("출현 목록 삭제 실패", e);
		}
	}

	@Override
	public Result copyAvail(long bannerId, Long fromBannerId) {
		Long gameId = adminDao.findGameId(bannerId);
		Long fromGameId = fromBannerId == null ? null : adminDao.findGameId(fromBannerId);
		if (gameId == null || fromGameId == null || !gameId.equals(fromGameId) || fromBannerId == bannerId) {
			return Result.fail("복사해 올 배너를 골라 주세요.");
		}
		try {
			int copied = adminDao.copyAvail(fromBannerId, bannerId);
			int pickups = adminDao.addPickupsToAvail(bannerId);
			return new Result(true, copied + "명을 복사했습니다."
					+ (pickups > 0 ? " 픽업 캐릭터 " + pickups + "명도 함께 넣었습니다." : ""), bannerId);
		} catch (SQLException e) {
			throw new DataAccessException("출현 목록 복사 실패", e);
		}
	}

	private Long findCharacter(long gameId, String name) {
		if (name == null || name.isBlank()) {
			return null;
		}
		List<Long> ids = adminDao.findCharacterIdsByName(gameId, name.trim());
		return ids.size() == 1 ? ids.get(0) : null;
	}
}
