package pickup.image.admin;

import java.util.List;

import jakarta.servlet.ServletContext;

import pickup.common.util.Option;
import pickup.game.GameVO;

/** 이미지 등록(F-54): 캐릭터, 배너, 재화, 게임에 이미지 파일을 연결한다. */
public interface ImageService {

	public record Result(boolean ok, String message) {
	}

	/**
	 * 설정 파일에 적힌 이미지 주소 틀. 없으면 빈 목록
	 *
	 * @param type character 또는 currency
	 */
	List<String> getImageSources(ServletContext context, GameVO game, String type);

	/** 이미지가 있는 캐릭터 수 */
	int countCharactersWithImage(long gameId);

	/**
	 * 캐릭터 이미지를 설정의 주소에서 한꺼번에 받아 이미지 폴더에 저장한다(F-54).
	 *
	 * @param onlyMissing 이미지가 없는 캐릭터만
	 * @param limit 최대 몇 명까지(시험용). null 이면 전부
	 */
	Result importCharacterImages(ServletContext context, GameVO game, boolean onlyMissing, Integer limit);

	/** 재화 아이콘을 설정의 주소에서 한꺼번에 받아 이미지 폴더에 저장한다(F-54). */
	Result importCurrencyImages(ServletContext context, GameVO game, boolean onlyMissing);

	/**
	 * 게임 공지의 배너 그림을 받아 줄여서 저장한다(F-54). 한국 서버 공지가 먼저이고, 없는 배너는 중국 서버 공지 그림을 쓴다.
	 * 중국판을 쓰던 배너는 한국 공지가 올라오면 바꾼다. 직접 올린 이미지는 건드리지 않는다.
	 */
	Result importBannerImages(ServletContext context, GameVO game);

	/** 설정에 배너 공지 그림 출처가 있는지 */
	boolean hasBannerArtSource(ServletContext context, GameVO game);

	List<ImageDao.ImageRow> getImages(long gameId);

	List<Option> getBanners(long gameId);

	List<Option> getCurrencies(long gameId);

	List<String> getCharacterNames(long gameId);

	int countCharacters(long gameId);

	String getImageDir();

	/**
	 * @param idText 배너·재화는 ID, 게임은 비움
	 * @param characterName 캐릭터는 이름
	 */
	Result upload(long gameId, String type, String idText, String characterName, byte[] bytes);

	Result remove(long gameId, String type, long id);
}
