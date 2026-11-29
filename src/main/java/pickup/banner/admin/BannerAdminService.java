package pickup.banner.admin;

import java.math.BigDecimal;
import java.util.List;

import pickup.banner.BannerType;
import pickup.banner.character.CharacterInfo;
import pickup.common.util.Option;
import pickup.common.util.PageResult;

/** 관리자: 배너 등록·수정(F-43), 픽업(F-44), 출현 목록(F-61) */
public interface BannerAdminService {

	int PAGE_SIZE = 30;

	/** 처리 결과. ok 가 false 이면 message 가 이유이다. */
	public record Result(boolean ok, String message, Long bannerId) {
		static Result fail(String message) {
			return new Result(false, message, null);
		}
	}

	PageResult<AdminBannerRow> searchBanners(long gameId, String status, String keyword, int page);

	/** 서버별 빈 일정 칸을 둔 새 폼 */
	BannerForm newForm(long gameId);

	/** 저장된 배너의 폼. 없으면 null */
	BannerForm loadForm(long bannerId);

	List<BannerType> getTypes(long gameId);

	List<Option> getRules(long gameId);

	Result saveBanner(BannerForm form);

	List<CharacterInfo> getPickups(long bannerId);

	List<String> getCharacterNames(long gameId);

	Result addPickup(long bannerId, String characterName, BigDecimal weight, Integer sortOrder);

	Result updatePickup(long bannerId, long characterId, BigDecimal weight, Integer sortOrder);

	Result removePickup(long bannerId, long characterId);

	List<CharacterInfo> getAvail(long bannerId);

	List<Option> getCopySources(long gameId, long exceptBannerId);

	Result addAvail(long bannerId, String characterName);

	/** 픽업 캐릭터는 빼지 않는다. */
	Result removeAvail(long bannerId, List<Long> characterIds);

	Result clearAvail(long bannerId);

	Result copyAvail(long bannerId, Long fromBannerId);
}
