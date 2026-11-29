package pickup.image.admin;

import java.sql.SQLException;
import java.util.List;

import pickup.common.util.Option;

/** 이미지 위치(image_path) 조회·저장(F-54). 대상 표는 이 클래스 안에서만 정한다. */
public interface ImageDao {

	public record ImageRow(String type, long id, String name, String path) {
	}

	/** 대상이 그 게임의 것이면 지금 이미지 위치(없으면 빈 글자), 아니면 null */
	String findPath(String type, long id, long gameId);

	void updatePath(String type, long id, long gameId, String path) throws SQLException;

	/** 이미지가 등록된 것들 */
	List<ImageRow> findImages(long gameId);

	int countCharacters(long gameId);

	List<Option> findBanners(long gameId);

	List<Option> findCurrencies(long gameId);

	/** 이름이 같은 캐릭터 ID */
	List<Long> findCharacterIds(long gameId, String name);

	/** 이미지 일괄 가져오기 대상 캐릭터. path 는 지금 이미지 위치(없으면 null) */
	public record CharacterTarget(long id, String externalId, String name, String path) {
	}

	/** 외부 ID 가 있는 캐릭터. onlyMissing 이면 이미지가 없는 캐릭터만 */
	List<CharacterTarget> findCharacterTargets(long gameId, boolean onlyMissing);

	int countCharactersWithImage(long gameId);
}
