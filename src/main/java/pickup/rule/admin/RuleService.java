package pickup.rule.admin;

import java.util.List;

import pickup.game.admin.SettingRows.PityGroupRow;
import pickup.game.admin.SettingRows.RarityRow;
import pickup.rule.RuleGuaranteeVO;

/**
 * 확률·천장 규칙 등록·수정(F-45). 저장한 규칙은 시뮬레이터(F-10, F-11)와 출현 목록 확률(F-60)에 바로 쓰인다.
 */
public interface RuleService {

	/** 화면에 늘 보이는 빈 보장 줄 수 */
	int EMPTY_GUARANTEE_LINES = 2;

	public record Result(boolean ok, String message, Long ruleId) {
		static Result fail(String message) {
			return new Result(false, message, null);
		}
	}

	List<RuleAdminDao.RuleRow> getRules(long gameId);

	List<RarityRow> getRarities(long gameId);

	List<PityGroupRow> getPityGroups(long gameId);

	List<RuleGuaranteeVO.Kind> getKinds();

	/** 게임의 등급마다 빈 확률 줄을 둔 새 폼 */
	RuleForm newForm(long gameId);

	/** 저장된 규칙. 없으면 null */
	RuleForm loadForm(long ruleId);

	/** 보장 입력 줄이 모자라면 빈 줄을 더한다. */
	void addEmptyGuaranteeLines(RuleForm form);

	Result save(RuleForm form);

	Result delete(long ruleId);
}
