package pickup.common.framework;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import pickup.banner.BannerDetailController;
import pickup.banner.BannerListController;
import pickup.banner.admin.AdminBannerFormController;
import pickup.banner.admin.AdminBannerListController;
import pickup.banner.admin.AdminBannerSaveController;
import pickup.banner.admin.item.AvailAddController;
import pickup.banner.admin.item.AvailClearController;
import pickup.banner.admin.item.AvailCopyController;
import pickup.banner.admin.item.AvailRemoveController;
import pickup.banner.admin.item.PickupAddController;
import pickup.banner.admin.item.PickupRemoveController;
import pickup.banner.admin.item.PickupUpdateController;
import pickup.common.web.ErrorController;
import pickup.gacha.SimulatorController;
import pickup.gacha.process.PullController;
import pickup.gacha.process.PullModeController;
import pickup.gacha.process.ResetController;
import pickup.gacha.process.StartStateController;
import pickup.gacha.process.WalletController;
import pickup.game.admin.AdminGameListController;
import pickup.game.admin.AdminGameSaveController;
import pickup.game.admin.AdminSettingDeleteController;
import pickup.game.admin.AdminSettingSaveController;
import pickup.image.ImageViewController;
import pickup.image.admin.AdminImageBulkController;
import pickup.image.admin.AdminImageListController;
import pickup.image.admin.AdminImageRemoveController;
import pickup.image.admin.AdminImageUploadController;
import pickup.importer.AdminImportApplyController;
import pickup.importer.AdminImportExcludeController;
import pickup.importer.AdminImportListController;
import pickup.importer.AdminImportRunController;
import pickup.link.LinkConsentController;
import pickup.link.LinkFetchController;
import pickup.link.LinkFormController;
import pickup.link.LinkSendCodeController;
import pickup.member.LoginController;
import pickup.member.LoginProcessController;
import pickup.member.LogoutController;
import pickup.rule.admin.AdminRuleDeleteController;
import pickup.rule.admin.AdminRuleFormController;
import pickup.rule.admin.AdminRuleListController;
import pickup.rule.admin.AdminRuleSaveController;

/**
 * URI 와 컨트롤러의 짝. 전체 목록과 화면(JSP)은 docs/03_implementation/URI_정보.md 에 정리했다.
 * <p>
 * 화면(폼)을 보여 주는 URI 는 mappings 에, 데이터를 바꾸는 처리 URI 는 process 에 넣는다.
 * 처리 URI 는 POST 로만 받는다.
 */
public class HandlerMapping {

	private final Map<String, Controller> mappings = new HashMap<>();
	private final Set<String> postOnly = new HashSet<>();

	public HandlerMapping() {
		// 공통
		mappings.put("/error.do", new ErrorController());
		mappings.put("/image/view.do", new ImageViewController());

		// 배너 목록·출현 목록
		mappings.put("/banner/list.do", new BannerListController());
		mappings.put("/banner/detail.do", new BannerDetailController());

		// 가챠 시뮬레이터
		mappings.put("/gacha/simulator.do", new SimulatorController());
		process("/gacha/pull.do", new PullController());
		process("/gacha/reset.do", new ResetController());
		process("/gacha/mode.do", new PullModeController());
		process("/gacha/wallet.do", new WalletController());
		process("/gacha/start.do", new StartStateController());

		// 게임 계정 연동(실험적)
		mappings.put("/link/form.do", new LinkFormController());
		process("/link/consent.do", new LinkConsentController());
		process("/link/sendCode.do", new LinkSendCodeController());
		process("/link/fetch.do", new LinkFetchController());

		// 로그인·로그아웃
		mappings.put("/member/login.do", new LoginController());
		process("/member/loginProcess.do", new LoginProcessController());
		mappings.put("/member/logout.do", new LogoutController());

		// 관리자: 배너·픽업·출현 목록
		mappings.put("/admin/banner/list.do", new AdminBannerListController());
		mappings.put("/admin/banner/form.do", new AdminBannerFormController());
		process("/admin/banner/save.do", new AdminBannerSaveController());
		process("/admin/banner/pickupAdd.do", new PickupAddController());
		process("/admin/banner/pickupUpdate.do", new PickupUpdateController());
		process("/admin/banner/pickupRemove.do", new PickupRemoveController());
		process("/admin/banner/availAdd.do", new AvailAddController());
		process("/admin/banner/availRemove.do", new AvailRemoveController());
		process("/admin/banner/availClear.do", new AvailClearController());
		process("/admin/banner/availCopy.do", new AvailCopyController());

		// 관리자: 데이터 가져오기
		mappings.put("/admin/import/list.do", new AdminImportListController());
		process("/admin/import/run.do", new AdminImportRunController());
		process("/admin/import/apply.do", new AdminImportApplyController());
		process("/admin/import/exclude.do", new AdminImportExcludeController());

		// 관리자: 확률·천장 규칙
		mappings.put("/admin/rule/list.do", new AdminRuleListController());
		mappings.put("/admin/rule/form.do", new AdminRuleFormController());
		process("/admin/rule/save.do", new AdminRuleSaveController());
		process("/admin/rule/delete.do", new AdminRuleDeleteController());

		// 관리자: 게임 설정
		mappings.put("/admin/game/list.do", new AdminGameListController());
		process("/admin/game/save.do", new AdminGameSaveController());
		process("/admin/game/settingSave.do", new AdminSettingSaveController());
		process("/admin/game/settingDelete.do", new AdminSettingDeleteController());

		// 관리자: 이미지
		mappings.put("/admin/image/list.do", new AdminImageListController());
		process("/admin/image/upload.do", new AdminImageUploadController());
		process("/admin/image/remove.do", new AdminImageRemoveController());
		process("/admin/image/bulk.do", new AdminImageBulkController());
	}

	private void process(String uri, Controller controller) {
		mappings.put(uri, controller);
		postOnly.add(uri);
	}

	public Controller getController(String uri) {
		return mappings.get(uri);
	}

	/** 데이터를 바꾸는 처리 URI 이면 true (POST 로만 받는다) */
	public boolean isPostOnly(String uri) {
		return postOnly.contains(uri);
	}
}
