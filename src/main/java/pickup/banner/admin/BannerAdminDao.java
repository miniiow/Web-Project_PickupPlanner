package pickup.banner.admin;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import pickup.banner.character.CharacterInfo;
import pickup.common.util.Option;

/** 관리자 배너 관리(F-43, F-44, F-61)용 조회·저장 */
public interface BannerAdminDao {

	int countBanners(long gameId, String status, String keyword);

	/** 기준 서버 일정의 시작일이 늦은 배너부터. 기준 서버 일정이 없는 배너는 뒤에 */
	List<AdminBannerRow> findBanners(long gameId, long baseServerId, String status, String keyword, int offset, int size);

	/** 배너 기본 정보와 일정. schedules 에는 서버별 빈 칸이 미리 들어 있어야 한다. 없는 배너이면 false */
	boolean loadForm(long bannerId, BannerForm form);

	/** 배너의 게임. 없는 배너이면 null */
	Long findGameId(long bannerId);

	/**
	 * 배너와 일정을 한 트랜잭션으로 저장한다. 일정은 입력한 서버 것만 남긴다.
	 *
	 * @param starts 서버별 시작 시각(form.getSchedules() 와 같은 순서, 입력하지 않은 서버는 null)
	 * @return 배너 ID
	 */
	long saveBanner(BannerForm form, List<LocalDateTime> starts, List<LocalDateTime> ends) throws SQLException;

	List<Option> findRules(long gameId);

	/** 출현 목록이 있는 배너(복사해 올 대상). 최근에 만든 배너부터 */
	List<Option> findBannersWithAvail(long gameId);

	/** 이름이 같은 캐릭터. 보통 한 명이다. */
	List<Long> findCharacterIdsByName(long gameId, String name);

	/** 입력 칸의 자동 완성용 이름 목록 */
	List<String> findCharacterNames(long gameId);

	List<CharacterInfo> findPickups(long bannerId);

	/** 이미 있는 픽업이면 SQLIntegrityConstraintViolationException */
	void addPickup(long bannerId, long characterId, BigDecimal weight, int sortOrder) throws SQLException;

	int updatePickup(long bannerId, long characterId, BigDecimal weight, int sortOrder) throws SQLException;

	int removePickup(long bannerId, long characterId) throws SQLException;

	int addAvail(long bannerId, long characterId) throws SQLException;

	int removeAvail(long bannerId, long characterId) throws SQLException;

	int clearAvail(long bannerId) throws SQLException;

	/** 다른 배너의 출현 목록을 더한다. 이미 있는 캐릭터는 건너뛴다. */
	int copyAvail(long fromBannerId, long toBannerId) throws SQLException;

	/** 출현 목록이 있는 배너이면 빠진 픽업 캐릭터를 목록에 넣는다(F-61). 넣은 수 */
	int addPickupsToAvail(long bannerId) throws SQLException;

	boolean isPickup(long bannerId, long characterId);
}
