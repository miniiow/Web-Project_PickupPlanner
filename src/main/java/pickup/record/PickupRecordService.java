package pickup.record;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import pickup.common.db.Sql;
import pickup.common.util.Option;
import pickup.common.util.PageResult;

/** {@link RecordService} 의 기본 구현 */
public class PickupRecordService implements RecordService {

	private final RecordDao dao = new RecordOracleDao();

	@Override
	public PageResult<RecordDao.RecordRow> getRecords(long memberId, int page) {
		int total = dao.count(memberId);
		int lastPage = total == 0 ? 1 : (total + PAGE_SIZE - 1) / PAGE_SIZE;
		int current = Math.max(1, Math.min(page, lastPage));
		return new PageResult<>(dao.findByMember(memberId, (current - 1) * PAGE_SIZE, PAGE_SIZE), current, PAGE_SIZE,
				total);
	}

	@Override
	public RecordDao.RecordRow getRecord(long memberId, long recordId) {
		return dao.find(memberId, recordId);
	}

	@Override
	public List<RecordDao.ResultRow> getResults(long recordId) {
		return dao.findResults(recordId);
	}

	@Override
	public boolean delete(long memberId, long recordId) {
		return dao.delete(memberId, recordId);
	}

	@Override
	public List<Option> getRecordedTypes(long memberId) {
		return dao.findRecordedTypes(memberId);
	}

	@Override
	public Stats getStats(long memberId, long bannerTypeId) {
		// 설정 확률: 배너 종류의 기본 규칙(천장으로 오르는 확률은 넣지 않은 값)
		Map<Long, Double> configured = new HashMap<>();
		Sql.query("SELECT rr.rarity_id, rr.base_rate FROM banner_type bt"
				+ " JOIN rule_rate rr ON rr.rule_id = bt.default_rule_id WHERE bt.banner_type_id = ?",
				rs -> configured.put(rs.getLong(1), rs.getDouble(2)), bannerTypeId);

		List<RecordDao.RarityCount> counts = dao.countByRarity(memberId, bannerTypeId);
		int pulls = counts.stream().mapToInt(RecordDao.RarityCount::count).sum();
		List<RateCompare> rates = new ArrayList<>();
		for (RecordDao.RarityCount c : counts) {
			rates.add(new RateCompare(c.rarityName(), c.rankNo(), c.count(), c.count() * 100.0 / pulls,
					configured.get(c.rarityId())));
		}
		return new Stats(pulls, topAverage(dao.findDraws(memberId, bannerTypeId)), rates);
	}

	/**
	 * 최고 등급이 한 번 나올 때까지 뽑은 횟수의 평균(F-39).
	 * 기록마다 시작할 때의 천장 횟수에서 세기 때문에, 중간 기록을 지워도 남은 값이 틀어지지 않는다.
	 */
	static TopAverage topAverage(List<RecordDao.Draw> draws) {
		long record = -1;
		int running = 0;
		int hits = 0;
		long sum = 0;
		for (RecordDao.Draw draw : draws) {
			if (draw.recordId() != record) {
				record = draw.recordId();
				running = draw.startMissCount();
			}
			running++;
			if (draw.top()) {
				hits++;
				sum += running;
				running = 0;
			}
		}
		return new TopAverage(hits, hits == 0 ? 0 : (double) sum / hits);
	}
}
