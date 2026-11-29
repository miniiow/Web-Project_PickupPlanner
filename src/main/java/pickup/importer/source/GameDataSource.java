package pickup.importer.source;

import java.io.IOException;
import java.util.Set;
import java.util.function.Predicate;

/**
 * 게임의 공개 데이터 형식을 읽는 부분. 공개 데이터 형식은 게임마다 달라서 이 부분만 게임별로 둔다.
 * 어떤 것을 쓸지는 코드가 아니라 설정 파일의 adapter 값으로 정한다.
 */
public interface GameDataSource {

	/**
	 * @param needInfo 이름·등급을 알아야 하는 캐릭터인지(DB 에 없거나 기준 서버 미출시). 이런 캐릭터가 있을 때만 캐릭터 표를 받는다.
	 * @param knownUnreleased DB 에 기준 서버 미출시로 들어 있는 캐릭터. 기준 서버에 나왔는지 확인한다.
	 */
	ImportData load(SourceConfig config, SourceFiles files, Predicate<String> needInfo, Set<String> knownUnreleased)
			throws IOException;

	/** 설정의 adapter 값으로 고른다. 없으면 null */
	static GameDataSource of(String adapter) {
		return switch (adapter == null ? "" : adapter) {
			case "arknights" -> new ArknightsDataSource();
			default -> null;
		};
	}
}
