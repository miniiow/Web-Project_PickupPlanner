package pickup.image.source;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import pickup.importer.source.SourceConfig;

/** 배너의 공지 그림 주소를 찾는 곳(F-54). 서버마다 공지 형식이 달라 구현을 나눈다. */
public interface BannerArtSource {

	/**
	 * 그림을 찾을 배너의 한 서버 일정
	 *
	 * @param startAt 그 서버의 현지 시각
	 */
	public record Schedule(long bannerId, String serverCode, String typeCode, String bannerName,
			LocalDateTime startAt) {
	}

	/** 설정에 이 출처가 있는지 */
	boolean isConfigured(SourceConfig config);

	/** 배너 ID → 그림 주소. 맞는 공지가 없는 배너는 빠진다. */
	Map<Long, String> findUrls(SourceConfig config, List<Schedule> schedules) throws IOException;
}
