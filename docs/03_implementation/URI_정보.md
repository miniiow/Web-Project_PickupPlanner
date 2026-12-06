# URI 정보

픽업 플래너의 화면 주소(URI), 처리하는 컨트롤러, 보여 주는 화면(JSP)을 정리한다.

- 작성일: 2026-11-30
- 버전: v0.3
- 변경 내용: v0.3 - 확률 계산 보유 재화 저장 추가 / v0.2 - 확률 계산, 재화 플래너, 회원, 기록·통계, 수입·이벤트·상품 관리 URI 추가(2차 구현, 2026-12-04)

## 구조

수업의 MVC(프론트 컨트롤러) 구조를 따른다.

1. 모든 요청 주소는 `.do`로 끝나고, `DispatcherServlet`(`@WebServlet("*.do")`)이 받는다.
2. `DispatcherServlet`은 컨텍스트 경로를 뺀 주소로 `HandlerMapping`에서 컨트롤러를 찾는다.
3. 컨트롤러는 `Controller` 인터페이스의 `handleRequest(request, response)`를 구현하고, 다음에 보여 줄 곳을 문자열로 돌려준다.
   - JSP 경로(예: `/WEB-INF/views/banner/list.jsp`): 그 JSP로 forward한다.
   - `redirect:/주소`(예: `redirect:/banner/list.do`): 컨텍스트 경로를 붙여 `sendRedirect`한다.
   - `null`: 컨트롤러가 응답을 직접 보냈다(이미지 파일, 404 등).
4. 폼을 보여 주는 URI와 처리하는 URI를 나눈다. 처리 URI는 POST로만 받는다(GET으로 열면 405).
5. 처리가 성공하면 화면 URI로 `redirect:` 한다(새로 고침해도 다시 처리되지 않게). 입력값이 틀리면 폼 JSP로 forward해서 입력값과 이유를 보여 준다.

| 클래스 | 위치 | 하는 일 |
|---|---|---|
| `DispatcherServlet` | `pickup.common.framework` | `*.do` 요청을 받아 컨트롤러를 부르고 forward/redirect 한다. 파일 올리기(multipart) 설정도 여기에 둔다. |
| `HandlerMapping` | `pickup.common.framework` | URI → 컨트롤러 짝. 처리 URI(POST 전용)를 따로 표시한다. |
| `Controller` | `pickup.common.framework` | 모든 컨트롤러가 구현하는 인터페이스 |

- 화면(JSP)은 모두 `/WEB-INF/views/` 아래에 있어 주소로 직접 열 수 없다. 아래 표의 View 칸은 이 접두어를 뺀 경로다.
- 관리자 URI(`/admin/*`)는 `AdminFilter`가 막는다. 로그인하지 않았으면 로그인 화면으로 보내고, 관리자가 아니면 403. 관리자 화면의 POST는 CSRF 토큰(`_csrf`)도 확인한다.
- 회원 전용 URI는 `MemberFilter`가 막는다(`/member/my.do`·`updateProcess.do`·`deleteProcess.do`, `/record/*`, `/planner/saveProcess.do`·`list.do`·`load.do`). 로그인하지 않았으면 로그인 화면으로 보내고, 회원의 POST는 CSRF 토큰도 확인한다. 로그인한 회원은 시뮬레이터 처리 URI(`/gacha/*`)에도 토큰이 필요하다.
- 컨트롤러 패키지는 `pickup.` 뒤에 시스템 이름이 온다(`pickup.banner`, `pickup.gacha` …).

## 사용자 화면

로그인 없이 쓸 수 있다.

| 기능 | URI | 방식 | Controller | View |
|---|---|---|---|---|
| 첫 화면 | `/` (index.jsp) | GET | - | 배너 목록으로 이동 |
| 배너 목록 (F-07, F-59) | `/banner/list.do` | GET | `pickup.banner.BannerListController` | `banner/list.jsp` |
| 배너 출현 목록 (F-60) | `/banner/detail.do?id=` | GET | `pickup.banner.BannerDetailController` | `banner/detail.jsp` |
| 시뮬레이터 화면 (F-08~F-14) | `/gacha/simulator.do?banner=` | GET | `pickup.gacha.SimulatorController` | `simulator/simulator.jsp` |
| 1회·10회 뽑기 | `/gacha/pull.do` | POST | `pickup.gacha.process.PullController` | 시뮬레이터 화면으로 이동 |
| 처음부터 | `/gacha/reset.do` | POST | `pickup.gacha.process.ResetController` | 시뮬레이터 화면으로 이동 |
| 뽑기 방식(자유/내 재화) | `/gacha/mode.do` | POST | `pickup.gacha.process.PullModeController` | 시뮬레이터 화면으로 이동 |
| 보유 재화 저장 | `/gacha/wallet.do` | POST | `pickup.gacha.process.WalletController` | 시뮬레이터 화면으로 이동 |
| 시작 상태 적용 (F-12) | `/gacha/start.do` | POST | `pickup.gacha.process.StartStateController` | 시뮬레이터 화면으로 이동 |
| 계정 연동 화면 (F-55, F-56) | `/link/form.do?banner=` | GET | `pickup.link.LinkFormController` | `link/link.jsp` |
| 연동 경고 확인 | `/link/consent.do` | POST | `pickup.link.LinkConsentController` | `link/link.jsp` |
| 인증 코드 보내기 | `/link/sendCode.do` | POST | `pickup.link.LinkSendCodeController` | `link/link.jsp` |
| 재화 가져오기 | `/link/fetch.do` | POST | `pickup.link.LinkFetchController` | 성공: 시뮬레이터 화면으로 이동<br>실패: `link/link.jsp` |
| 획득 확률·필요 횟수 계산 (F-18, F-19) | `/probability/form.do?banner=` | GET | `pickup.probability.ProbabilityFormController` | `probability/form.jsp` |
| 확률 계산 보유 재화 저장 (F-20) | `/probability/wallet.do` | POST | `pickup.probability.ProbabilityWalletController` | 확률 계산 화면으로 이동 |
| 재화 플래너 (F-20~F-31, F-35) | `/planner/form.do?game=&banner=` | GET | `pickup.planner.PlannerFormController` | `planner/form.jsp` |
| 이미지 내보내기 | `/image/view.do?path=` | GET | `pickup.image.ImageViewController` | 이미지 파일(없으면 404) |
| 오류 화면 | `/error.do` | (web.xml error-page) | `pickup.common.web.ErrorController` | `common/error.jsp` |

## 로그인·회원

| 기능 | URI | 방식 | Controller | View |
|---|---|---|---|---|
| 로그인 폼 (F-02) | `/member/login.do` | GET | `pickup.member.LoginController` | `member/login.jsp` |
| 로그인 처리 | `/member/loginProcess.do` | POST | `pickup.member.LoginProcessController` | 성공: 관리자 배너 목록(또는 `next`)으로 이동<br>실패: `member/login.jsp` 다시 표시 |
| 로그아웃 (F-03) | `/member/logout.do` | GET | `pickup.member.LogoutController` | 세션 삭제 후 첫 화면으로 이동 |
| 회원가입 폼 (F-01) | `/member/join.do` | GET | `pickup.member.JoinController` | `member/join.jsp` |
| 회원가입 처리 | `/member/joinProcess.do` | POST | `pickup.member.JoinProcessController` | 성공: 로그인 화면으로 이동<br>실패: `member/join.jsp` |
| 내 정보 (F-04) | `/member/my.do` | GET | `pickup.member.MyPageController` | `member/my.jsp` (회원) |
| 내 정보 수정 (F-05) | `/member/updateProcess.do` | POST | `pickup.member.UpdateProcessController` | 성공: 내 정보로 이동<br>실패: `member/my.jsp` |
| 회원 탈퇴 (F-06) | `/member/deleteProcess.do` | POST | `pickup.member.DeleteProcessController` | 성공: 첫 화면으로 이동<br>실패: `member/my.jsp` |

## 회원 화면

로그인한 회원만 쓸 수 있다. 회원의 천장 상태(F-16)와 뽑기 기록(F-36)은 시뮬레이터 처리 URI에서 함께 저장한다.

| 기능 | URI | 방식 | Controller | View |
|---|---|---|---|---|
| 뽑기 기록 목록 (F-37) | `/record/list.do` | GET | `pickup.record.RecordListController` | `record/list.jsp` |
| 뽑기 기록 상세 (F-38) | `/record/detail.do?id=` | GET | `pickup.record.RecordDetailController` | `record/detail.jsp` |
| 기록 삭제 (F-58) | `/record/deleteProcess.do` | POST | `pickup.record.RecordDeleteController` | 기록 목록으로 이동 |
| 통계 (F-39, F-40) | `/record/stats.do` | GET | `pickup.record.StatsController` | `record/stats.jsp` |
| 재화 계획 저장 (F-32) | `/planner/saveProcess.do` | POST | `pickup.planner.PlanSaveController` | 저장한 계획 목록으로 이동 |
| 저장한 계획 목록 (F-33) | `/planner/list.do` | GET | `pickup.planner.PlanListController` | `planner/list.jsp` |
| 계획 불러오기 (F-34) | `/planner/load.do?id=` | GET | `pickup.planner.PlanLoadController` | 입력값을 채운 플래너 화면으로 이동 |

## 관리자 화면

### 배너·픽업·출현 목록

| 기능 | URI | 방식 | Controller | View |
|---|---|---|---|---|
| 배너 관리 목록 | `/admin/banner/list.do` | GET | `pickup.banner.admin.AdminBannerListController` | `admin/banner-list.jsp` |
| 배너 등록·수정 폼 (F-43) | `/admin/banner/form.do?id=`(수정)<br>`?game=`(새 배너) | GET | `pickup.banner.admin.AdminBannerFormController` | `admin/banner-edit.jsp` |
| 배너 저장 | `/admin/banner/save.do` | POST | `pickup.banner.admin.AdminBannerSaveController` | 성공: 수정 폼으로 이동<br>실패: `admin/banner-edit.jsp` |
| 픽업 추가 (F-44) | `/admin/banner/pickupAdd.do` | POST | `pickup.banner.admin.item.PickupAddController` | 수정 폼의 픽업 칸으로 이동 |
| 픽업 수정 | `/admin/banner/pickupUpdate.do` | POST | `pickup.banner.admin.item.PickupUpdateController` | 〃 |
| 픽업 빼기 | `/admin/banner/pickupRemove.do` | POST | `pickup.banner.admin.item.PickupRemoveController` | 〃 |
| 출현 목록에 넣기 (F-61) | `/admin/banner/availAdd.do` | POST | `pickup.banner.admin.item.AvailAddController` | 수정 폼의 출현 목록 칸으로 이동 |
| 고른 캐릭터 빼기 | `/admin/banner/availRemove.do` | POST | `pickup.banner.admin.item.AvailRemoveController` | 〃 |
| 출현 목록 모두 지우기 | `/admin/banner/availClear.do` | POST | `pickup.banner.admin.item.AvailClearController` | 〃 |
| 다른 배너 목록 복사 | `/admin/banner/availCopy.do` | POST | `pickup.banner.admin.item.AvailCopyController` | 〃 |

### 데이터 가져오기

| 기능 | URI | 방식 | Controller | View |
|---|---|---|---|---|
| 가져오기 화면·확인 대기 목록 (F-52) | `/admin/import/list.do?game=` | GET | `pickup.importer.AdminImportListController` | `admin/imports.jsp` |
| 가져오기 실행 (F-50, F-51) | `/admin/import/run.do` | POST (파일) | `pickup.importer.AdminImportRunController` | 가져오기 화면으로 이동 |
| 반영 (F-53) | `/admin/import/apply.do` | POST | `pickup.importer.AdminImportApplyController` | 〃 (`all=Y`면 모두) |
| 제외 (F-53) | `/admin/import/exclude.do` | POST | `pickup.importer.AdminImportExcludeController` | 〃 (`all=Y`면 모두) |

### 확률·천장 규칙

| 기능 | URI | 방식 | Controller | View |
|---|---|---|---|---|
| 규칙 목록 | `/admin/rule/list.do?game=` | GET | `pickup.rule.admin.AdminRuleListController` | `admin/rule-list.jsp` |
| 규칙 등록·수정 폼 (F-45) | `/admin/rule/form.do?id=`(수정)<br>`?game=`(새 규칙) | GET | `pickup.rule.admin.AdminRuleFormController` | `admin/rule-edit.jsp` |
| 규칙 저장 | `/admin/rule/save.do` | POST | `pickup.rule.admin.AdminRuleSaveController` | 성공: 수정 폼으로 이동<br>실패: `admin/rule-edit.jsp` |
| 규칙 지우기 | `/admin/rule/delete.do` | POST | `pickup.rule.admin.AdminRuleDeleteController` | 성공: 규칙 목록으로 이동<br>쓰는 중이면: 수정 폼으로 이동 |

### 게임 설정

| 기능 | URI | 방식 | Controller | View |
|---|---|---|---|---|
| 게임 목록·설정 (F-41, F-42) | `/admin/game/list.do`<br>`?id=`(그 게임의 설정) | GET | `pickup.game.admin.AdminGameListController` | `admin/games.jsp` |
| 게임 추가·저장 | `/admin/game/save.do` | POST | `pickup.game.admin.AdminGameSaveController` | 게임 설정으로 이동 |
| 설정 한 줄 추가·저장 | `/admin/game/settingSave.do` | POST | `pickup.game.admin.AdminSettingSaveController` | 〃 (`section`: server, rarity, currency, exchange, cost, type) |
| 설정 한 줄 지우기 | `/admin/game/settingDelete.do` | POST | `pickup.game.admin.AdminSettingDeleteController` | 〃 |

### 이미지

| 기능 | URI | 방식 | Controller | View |
|---|---|---|---|---|
| 이미지 등록 화면 (F-54) | `/admin/image/list.do?game=` | GET | `pickup.image.admin.AdminImageListController` | `admin/images.jsp` |
| 이미지 올리기 | `/admin/image/upload.do` | POST (파일) | `pickup.image.admin.AdminImageUploadController` | 이미지 화면으로 이동 |
| 이미지 지우기 | `/admin/image/remove.do` | POST | `pickup.image.admin.AdminImageRemoveController` | 〃 |
| 캐릭터 이미지·재화 아이콘·배너 그림 한꺼번에 가져오기 (`type=character`·`currency`·`banner`) | `/admin/image/bulk.do` | POST | `pickup.image.admin.AdminImageBulkController` | 〃 |

### 수입·이벤트·상품

| 기능 | URI | 방식 | Controller | View |
|---|---|---|---|---|
| 정기 수입 목록 | `/admin/income/list.do?game=` | GET | `pickup.income.admin.AdminIncomeListController` | `admin/incomes.jsp` |
| 정기 수입 저장 (F-46) | `/admin/income/save.do` | POST | `pickup.income.admin.AdminIncomeSaveController` | 수입 목록으로 이동 |
| 정기 수입 지우기 | `/admin/income/delete.do` | POST | `pickup.income.admin.AdminIncomeDeleteController` | 〃 |
| 이벤트 목록 | `/admin/event/list.do?game=` | GET | `pickup.event.admin.AdminEventListController` | `admin/event-list.jsp` |
| 이벤트 등록·수정 폼 (F-47) | `/admin/event/form.do?id=`(수정)<br>`?game=`(새 이벤트) | GET | `pickup.event.admin.AdminEventFormController` | `admin/event-edit.jsp` |
| 이벤트 저장 | `/admin/event/save.do` | POST | `pickup.event.admin.AdminEventSaveController` | 성공: 이벤트 목록 또는 수정 폼으로 이동<br>실패: `admin/event-edit.jsp` |
| 이벤트 지우기 | `/admin/event/delete.do` | POST | `pickup.event.admin.AdminEventDeleteController` | 이벤트 목록으로 이동(쓰는 중이면 사용 안 함) |
| 패키지 목록 | `/admin/package/list.do?game=` | GET | `pickup.shop.admin.AdminPackageListController` | `admin/package-list.jsp` |
| 패키지 등록·수정 폼 (F-48) | `/admin/package/form.do?id=`<br>`?game=` | GET | `pickup.shop.admin.AdminPackageFormController` | `admin/package-edit.jsp` |
| 패키지 저장 | `/admin/package/save.do` | POST | `pickup.shop.admin.AdminPackageSaveController` | 성공: 패키지 목록 또는 수정 폼으로 이동<br>실패: `admin/package-edit.jsp` |
| 패키지 지우기 | `/admin/package/delete.do` | POST | `pickup.shop.admin.AdminPackageDeleteController` | 패키지 목록으로 이동(쓰는 중이면 사용 안 함) |
| 오리지늄 판매 구간 목록 | `/admin/product/list.do?game=` | GET | `pickup.shop.admin.AdminProductListController` | `admin/products.jsp` |
| 판매 구간 저장 (F-49) | `/admin/product/save.do` | POST | `pickup.shop.admin.AdminProductSaveController` | 판매 구간 목록으로 이동 |
| 판매 구간 지우기 | `/admin/product/delete.do` | POST | `pickup.shop.admin.AdminProductDeleteController` | 〃 |

## 공통 부모 클래스

처리 컨트롤러 중 하는 일이 비슷한 것은 부모 클래스를 상속받는다. 부모가 파라미터 확인과 돌아갈 주소를 맡고, 자식은 처리만 한다.

| 부모 (abstract) | 자식 | 부모가 하는 일 |
|---|---|---|
| `pickup.gacha.process.SimulatorProcessController` | Pull, Reset, PullMode, Wallet, StartState | 배너 확인, 안내 문구 저장, 시뮬레이터 화면으로 이동 |
| `pickup.banner.admin.item.BannerItemController` | PickupAdd/Update/Remove, AvailAdd/Remove/Clear/Copy | 배너 확인, 결과 안내, 수정 폼의 해당 칸으로 이동 |
| `pickup.importer.ImportProcessController` | AdminImportRun, Apply, Exclude | 게임·관리자 확인, 가져오기 화면으로 이동 |
| `pickup.link.LinkPageController` | LinkForm, Consent, SendCode, Fetch | 돌아갈 배너·게임 찾기, 연동 화면 값 채우기 |

## 정적 파일

`.do`가 아닌 주소는 컨트롤러를 거치지 않는 파일이다.

| 주소 | 내용 |
|---|---|
| `/css/style.css` | 화면 꾸밈 |
| `/js/keep-scroll.js` | 폼을 보낸 뒤 같은 화면으로 돌아오면 스크롤 위치를 지킨다 |
| `/img/no-image.svg` | 이미지가 없을 때 쓰는 기본 이미지 |
