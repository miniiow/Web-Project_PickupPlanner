package pickup.importer;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

import pickup.common.web.AdminFlash;

/** 가져온 내용 반영(F-53). POST /admin/import/apply.do (game, item 여러 개 또는 all=Y) */
public class AdminImportApplyController extends ImportProcessController {

	@Override
	protected void process(HttpServletRequest request, long gameId, Long memberId) {
		List<Long> ids = targetIds(request, gameId);
		if (ids.isEmpty()) {
			AdminFlash.set(request, "반영할 항목을 골라 주세요.", true);
			return;
		}
		AdminFlash.set(request, String.join("\n", limit(importService.apply(gameId, ids, memberId))), false);
	}
}
