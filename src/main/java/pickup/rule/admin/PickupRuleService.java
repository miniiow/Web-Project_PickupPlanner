package pickup.rule.admin;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import pickup.common.db.DataAccessException;
import pickup.common.db.Sql;
import pickup.common.web.Params;
import pickup.game.admin.GameSettingDao;
import pickup.game.admin.GameSettingOracleDao;
import pickup.game.admin.SettingRows.PityGroupRow;
import pickup.game.admin.SettingRows.RarityRow;
import pickup.rule.RuleGuaranteeVO;

/** {@link RuleService} 의 기본 구현 */
public class PickupRuleService implements RuleService {

	private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
	private static final Pattern CODE = Pattern.compile("[A-Za-z0-9_-]{1,30}");

	private final RuleAdminDao dao = new RuleAdminOracleDao();
	private final GameSettingDao gameDao = new GameSettingOracleDao();

	@Override
	public List<RuleAdminDao.RuleRow> getRules(long gameId) {
		return dao.findRules(gameId);
	}

	@Override
	public List<RarityRow> getRarities(long gameId) {
		return gameDao.findRarities(gameId);
	}

	@Override
	public List<PityGroupRow> getPityGroups(long gameId) {
		return gameDao.findPityGroups(gameId);
	}

	@Override
	public List<RuleGuaranteeVO.Kind> getKinds() {
		return List.of(RuleGuaranteeVO.Kind.values());
	}

	@Override
	public RuleForm newForm(long gameId) {
		RuleForm form = new RuleForm();
		form.setGameId(gameId);
		for (RarityRow r : gameDao.findRarities(gameId)) {
			form.getRates().add(new RuleForm.RateLine(r.id(), r.name(), r.rankNo()));
			if (r.top()) {
				form.setPityRarityId(r.id());
			}
		}
		return form;
	}

	@Override
	public RuleForm loadForm(long ruleId) {
		Long gameId = dao.findGameId(ruleId);
		if (gameId == null) {
			return null;
		}
		RuleForm form = newForm(gameId);
		dao.loadForm(ruleId, form);
		return form;
	}

	@Override
	public void addEmptyGuaranteeLines(RuleForm form) {
		long blanks = form.getGuarantees().stream().filter(RuleForm.GuaranteeLine::isBlank).count();
		for (long i = blanks; i < EMPTY_GUARANTEE_LINES; i++) {
			form.getGuarantees().add(new RuleForm.GuaranteeLine());
		}
	}

	@Override
	public Result save(RuleForm form) {
		if (!form.isNew()) {
			Long gameId = dao.findGameId(form.getId());
			if (gameId == null || gameId != form.getGameId()) {
				return Result.fail("수정할 규칙을 찾을 수 없습니다.");
			}
		}
		if (form.getName().isEmpty() || form.getName().length() > 100) {
			return Result.fail("규칙 이름은 1~100자로 입력해 주세요.");
		}
		if (form.getDescription().length() > 1000) {
			return Result.fail("설명은 1000자 이하로 입력해 주세요.");
		}

		// 천장 범위와 묶음 (F-11)
		if ("GROUP".equals(form.getPityScope())) {
			if (form.getPityGroupId() == null) {
				if (!CODE.matcher(form.getNewGroupCode()).matches() || form.getNewGroupName().isEmpty()
						|| form.getNewGroupName().length() > 50) {
					return Result.fail("천장을 함께 쓰는 묶음을 고르거나, 새 묶음의 코드(영문·숫자)와 이름을 입력해 주세요.");
				}
			} else if (getPityGroups(form.getGameId()).stream().noneMatch(g -> g.id() == form.getPityGroupId())) {
				return Result.fail("천장 묶음이 올바르지 않습니다.");
			}
		} else if ("BANNER".equals(form.getPityScope())) {
			form.setPityGroupId(null);
		} else {
			return Result.fail("천장 범위를 골라 주세요.");
		}

		// 천장 (F-45)
		List<RarityRow> rarities = getRarities(form.getGameId());
		if (form.getPityRarityId() == null || rarities.stream().noneMatch(r -> r.id() == form.getPityRarityId())) {
			return Result.fail("천장이 적용되는 등급을 골라 주세요.");
		}
		Integer startCount = Params.toInt(form.getPityStartCount());
		if (startCount == null || startCount < 0 || startCount > 10000) {
			return Result.fail("천장이 시작되는 횟수는 0 이상의 정수로 입력해 주세요.");
		}
		BigDecimal stepRate = percent(form.getPityStepRate());
		if (stepRate == null) {
			return Result.fail("천장 이후 올라가는 확률은 0~100 사이의 숫자(소수 둘째 자리까지)로 입력해 주세요.");
		}

		// 등급별 확률과 픽업 몫 (Sec-005: 합이 100)
		List<BigDecimal[]> rates = new ArrayList<>();
		BigDecimal sum = BigDecimal.ZERO;
		for (RuleForm.RateLine line : form.getRates()) {
			BigDecimal base = line.getBaseRate().isEmpty() ? BigDecimal.ZERO : percent(line.getBaseRate());
			BigDecimal share = line.getShareRate().isEmpty() ? BigDecimal.ZERO : percent(line.getShareRate());
			if (base == null || share == null) {
				return Result.fail(line.getRarityName() + "의 확률과 픽업 몫은 0~100 사이의 숫자(소수 둘째 자리까지)로 입력해 주세요.");
			}
			rates.add(new BigDecimal[] { base, share });
			sum = sum.add(base);
		}
		if (sum.compareTo(HUNDRED) != 0) {
			return Result.fail("등급별 확률의 합이 100%가 되어야 합니다. 지금 합: " + sum.stripTrailingZeros().toPlainString() + "%");
		}

		// 보장
		List<Object[]> guarantees = new ArrayList<>();
		int lineNo = 0;
		for (RuleForm.GuaranteeLine g : form.getGuarantees()) {
			lineNo++;
			if (g.isBlank()) {
				continue;
			}
			RuleGuaranteeVO.Kind kind;
			try {
				kind = RuleGuaranteeVO.Kind.valueOf(g.getKind());
			} catch (IllegalArgumentException e) {
				return Result.fail("보장 " + lineNo + "번째 줄의 종류를 골라 주세요.");
			}
			Integer trigger = Params.toInt(g.getTriggerCount());
			if (trigger == null || trigger <= 0 || trigger > 10000) {
				return Result.fail("보장 " + lineNo + "번째 줄의 기준 횟수는 1 이상의 정수로 입력해 주세요.");
			}
			if (g.getRarityId() == null || rarities.stream().noneMatch(r -> r.id() == g.getRarityId())) {
				return Result.fail("보장 " + lineNo + "번째 줄의 대상 등급을 골라 주세요.");
			}
			if (g.getDescription().length() > 500) {
				return Result.fail("보장 " + lineNo + "번째 줄의 설명은 500자 이하로 입력해 주세요.");
			}
			guarantees.add(new Object[] { kind.name(), trigger, g.getRarityId(), g.isDistinct(),
					g.getDescription().isEmpty() ? null : g.getDescription() });
		}

		try {
			long id = dao.save(form, startCount, stepRate, rates, guarantees);
			return new Result(true, form.isNew() ? "규칙을 등록했습니다." : "규칙을 수정했습니다.", id);
		} catch (SQLException e) {
			String message = Sql.constraintMessage(e);
			if (message != null) {
				return Result.fail(message);
			}
			throw new DataAccessException("규칙 저장 실패", e);
		}
	}

	@Override
	public Result delete(long ruleId) {
		Long gameId = dao.findGameId(ruleId);
		if (gameId == null) {
			return Result.fail("규칙을 찾을 수 없습니다.");
		}
		try {
			dao.delete(ruleId, gameId);
			return new Result(true, "규칙을 지웠습니다.", null);
		} catch (SQLException e) {
			if (e.getErrorCode() == 2292) {
				return Result.fail("배너나 배너 종류가 쓰고 있는 규칙이라 지울 수 없습니다. 사용하지 않음으로 바꿔 주세요.");
			}
			String message = Sql.constraintMessage(e);
			if (message != null) {
				return Result.fail(message);
			}
			throw new DataAccessException("규칙 삭제 실패", e);
		}
	}

	/** 0~100, 소수 둘째 자리까지. 아니면 null */
	private static BigDecimal percent(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			BigDecimal d = new BigDecimal(value.trim());
			if (d.signum() < 0 || d.compareTo(HUNDRED) > 0 || d.stripTrailingZeros().scale() > 2) {
				return null;
			}
			return d;
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
