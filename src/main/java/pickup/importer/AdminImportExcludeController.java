package pickup.importer;

import jakarta.servlet.http.HttpServletRequest;

import pickup.common.web.AdminFlash;

/** 가져온 내용 제외(F-53). POST /admin/import/exclude.do (game, item 여러 개 또는 all=Y) */
public class AdminImportExcludeController extends ImportProcessController {

	@Override
	protected void process(HttpServletRequest request, long gameId, Long memberId) {
		int count = importService.exclude(gameId, targetIds(request, gameId), memberId);
		AdminFlash.set(request, count + "건을 제외했습니다.", count == 0);
	}
}
