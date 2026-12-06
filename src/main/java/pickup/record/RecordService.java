package pickup.record;

import java.util.List;

import pickup.common.util.Option;
import pickup.common.util.PageResult;

/** 기록 목록·상세·삭제(F-37, F-38, F-58)와 통계(F-39, F-40) */
public interface RecordService {

	int PAGE_SIZE = 20;

	/** 최고 등급이 이 횟수보다 적게 나왔으면 평균을 믿기 어렵다고 알린다. */
	int FEW_HITS = 5;

	/** 뽑은 횟수가 이보다 적으면 비율이 크게 다를 수 있다고 알린다. */
	int FEW_PULLS = 300;

	/** average 는 hits 가 0 이면 의미 없다. */
	public record TopAverage(int hits, double average) {

		public String averageText() {
			return String.format("%.1f", average);
		}
	}

	/** 등급 하나의 실제 비율과 설정 확률(%). 설정이 없으면 configured 는 null */
	public record RateCompare(String rarityName, int rankNo, int count, double actual, Double configured) {

		public String actualText() {
			return String.format("%.2f%%", actual);
		}

		public String configuredText() {
			return configured == null ? "-" : String.format("%.2f%%", configured);
		}
	}

	public record Stats(int pulls, TopAverage top, List<RateCompare> rates) {
	}

	PageResult<RecordDao.RecordRow> getRecords(long memberId, int page);

	RecordDao.RecordRow getRecord(long memberId, long recordId);

	/** 기록의 결과. 본인 기록인지는 getRecord 로 먼저 확인한다. */
	List<RecordDao.ResultRow> getResults(long recordId);

	boolean delete(long memberId, long recordId);

	List<Option> getRecordedTypes(long memberId);

	Stats getStats(long memberId, long bannerTypeId);
}
