# 픽업 플래너 - 개인 프로젝트

가챠 게임의 실제 배너와 천장 규칙으로 뽑기를 시뮬레이션하고, 내 재화로 목표 배너에서 원하는 캐릭터를 얻을 확률을 계산해 주는 재화 관리 플래너를 만듭니다.

첫 지원 게임은 명일방주이며, 이후 다른 게임도 데이터만 추가해서 지원할 수 있는 구조를 목표로 합니다.

## 주요 기능

- **가챠 시뮬레이터**: 실제 배너 정보로 1회·10회 뽑기, 천장과 픽업 확률 반영, 배너 종류별 천장 이어짐 반영
  - 시작 상태 직접 설정 (현재 천장 카운트, 픽업 확정 여부)
  - 자유 뽑기(재화 무관) / 내 재화로 뽑기(입력한 재화만큼만, 남은 재화 표시)
- **획득 확률 계산**: 현재 천장 카운트, 뽑기 가능 횟수, 배너 규칙으로 픽업 캐릭터 획득 확률 계산
- **재화 플래너**: 현재 재화와 목표 배너 날짜까지 얻을 수 있는 재화를 합산해 뽑기 횟수로 환산하고 획득 확률까지 계산
  - 한국 서버 기준이며, 중국 서버가 약 6개월 먼저 운영되므로 중국 서버의 가챠 일정·이벤트·판매 예정 패키지를 한국 서버 일정으로 반영해 미래 배너까지 계산
  - 합산 항목을 사용자가 선택: 정기 수입(일일 퀘스트·로그인 등), 이벤트 보상, 패키지
  - 패키지는 기간 한정 패키지와 상시 판매 패키지를 구분하고, 오리지늄은 금액 구간별 상시 판매로 취급하며, 종류와 개수를 사용자가 직접 선택
  - 이벤트별 판매 패키지와 오리지늄 구매 횟수를 선택해 계산에 반영
  - 무과금 기준이 기본이고, 패키지·오리지늄을 포함하면 늘어나는 뽑기 횟수를 비교로 표시
- **기록과 통계 (회원)**: 시뮬레이션 기록, 최고 등급이 나오기까지 평균 횟수, 설정 확률과 실제 결과 비교
- **관리자**: 게임, 배너·픽업, 확률 규칙, 정기 수입, 이벤트 보상, 패키지 관리와 게임 데이터(JSON) 가져오기
  - 새 배너·이벤트는 공개 데이터 저장소에서 자동으로 가져오고, 관리자가 새로 생긴 것과 바뀐 것을 확인한 뒤 반영 (자동으로 가져오지 못하면 파일로 직접 가져오기)
- **게임 이미지**: 캐릭터, 배너, 재화를 이미지로 표시하고, 불러오지 못하면 글자로 표시. 이미지의 저작권은 게임 회사에 있으며 이 프로그램은 비공식 팬 프로젝트임을 화면에 안내
- **여러 게임 지원 구조**: 재화 종류, 환산 비율, 등급, 천장 규칙, 정기 수입을 테이블로 분리해 게임별 코드 분기 없이 확장
- **계정 연동**: 게임 계정의 재화를 자동으로 가져오는 선택 기능이며(비회원도 사용 가능), 비공식 방식이라 "실험적 기능"으로 경고와 함께 제공
- **회원과 비회원**: 시뮬레이터, 확률 계산, 재화 플래너는 비회원도 사용할 수 있고, 천장 상태 저장·기록·통계·재화 계획 저장은 회원 전용

## 프로젝트 구조

MVC(프론트 컨트롤러) 구조입니다. 모든 요청(`*.do`)을 `DispatcherServlet`이 받아 `HandlerMapping`에서 찾은 컨트롤러에 넘기고, 컨트롤러가 돌려준 JSP를 보여 줍니다. URI 목록은 [docs/03_implementation/URI_정보.md](docs/03_implementation/URI_정보.md)에 있습니다.

```text
.
├── docs/                      # 프로젝트 산출물 문서
├── guides/                    # 커밋 정책, 고객 요청사항
├── link-helper/               # 게임 계정 연동 도우미(Python, 실험적)
├── src/main/java/pickup/      # 패키지는 시스템별로 나눈다
│   ├── common/                # framework(DispatcherServlet, HandlerMapping, Controller), db, web, util
│   ├── banner/                # 배너 목록·출현 목록, admin(배너 관리), admin.item(픽업·출현 목록), character
│   ├── gacha/                 # 시뮬레이터 화면, process(뽑기 등 처리), engine(뽑기 엔진)
│   ├── rule/                  # 확률·천장 규칙, admin(규칙 관리)
│   ├── game/                  # 게임·서버·재화, admin(게임 설정)
│   ├── probability/           # 획득 확률·필요 횟수 계산
│   ├── planner/               # 재화 플래너, 계획 저장·불러오기
│   ├── record/                # 뽑기 기록과 통계(회원)
│   ├── income/, event/, shop/ # 정기 수입, 이벤트, 패키지·오리지늄 판매(각각 admin)
│   ├── importer/              # 공개 데이터 가져오기, source(게임별 데이터 읽기)
│   ├── image/                 # 이미지 내보내기, admin(이미지 등록)
│   ├── link/                  # 게임 계정 연동
│   └── member/                # 회원가입·로그인·내 정보, security, tool(관리자 계정 SQL 도구)
├── src/main/webapp/
│   ├── WEB-INF/views/         # 화면 (JSP)
│   ├── WEB-INF/import/        # 게임별 가져오기 설정
│   ├── css/, js/, img/
│   └── index.jsp              # 배너 목록으로 이동
└── README.md
```

- DAO와 서비스는 인터페이스와 구현 클래스로 나눕니다(`XxxDao` → `XxxOracleDao`, `XxxService` → `PickupXxxService`).
- 데이터를 담는 클래스는 `XxxVO`로 이름 붙입니다(예: `BannerDetailVO`, `CharacterVO`).

## 실행 방법

필요한 것: JDK 21, Tomcat 11, Oracle(직접 설치 또는 Docker), 이클립스(Dynamic Web Project로 가져오기). 이클립스 프로젝트 설정(`.classpath`, `.project`, `.settings/`)이 저장소에 있어 폴더를 그대로 가져오면 됩니다.

1. 아래 "DB 준비"의 SQL을 순서대로 실행합니다.
2. `src/main/webapp/WEB-INF/db.properties.example`을 같은 폴더에 `db.properties`로 복사해 DB 주소·계정·비밀번호를 채웁니다(이 파일은 저장소에 올리지 않습니다). 환경 변수 `DB_URL` 등으로도 지정할 수 있습니다.
3. Oracle JDBC 드라이버(`ojdbc11.jar`)를 Tomcat의 `lib` 폴더에 넣습니다.
4. 이클립스에서 Tomcat 11에 프로젝트를 올려 실행하고 `http://localhost:8080/PickupPlanner/`(프로젝트 이름에 따라 다름)로 접속합니다.
5. 관리자 화면(`/admin/...`)은 관리자 계정이 있어야 합니다. `member/tool/AdminAccountTool`을 이클립스에서 실행하면 계정 SQL이 만들어집니다.

화면 이미지는 저장소에 없습니다. 관리자 화면의 이미지 메뉴에서 가져오면 서버의 이미지 폴더(`사용자 홈/pickupplanner-images`)에 저장됩니다. 이미지가 없어도 기본 그림으로 동작합니다.

## 시연하는 방법

### 1. 시연 데이터 넣기
"DB 준비"의 SQL까지 실행한 뒤 `docs/02_database/시연_데이터.sql`을 PICKUP 계정으로 실행합니다(정기 수입, 패키지, 이벤트 보상 예시 값. 가격·보상은 예시입니다). 배너·이벤트 일정은 관리자 화면의 "데이터 가져오기"로 가져오고, 배너·캐릭터 그림은 관리자 이미지 메뉴에서 가져옵니다. 이미지가 없어도 동작합니다.

### 2. 웹 서버 켜기
이클립스에서 Tomcat 11에 프로젝트를 올려 실행합니다("실행 방법" 참고). 사용자 화면은 `/`, 관리자 화면은 `/admin/...`입니다. 관리자 화면은 관리자로 로그인해야 열립니다.

### 3. (선택) 계정 연동 도우미 켜기
게임 계정에서 보유 재화를 가져오는 기능(실험적)은 파이썬으로 만든 별도 프로그램이 필요합니다. 연동 없이도 모든 기능을 쓸 수 있으니 시연에 꼭 필요하지는 않습니다.

```powershell
pip install arkprts
python link-helper/app.py
```

- 새 터미널 창에서 실행하고 시연 내내 켜 둡니다. Python 3.10 이상이 필요합니다.
- `http://127.0.0.1:8765/health`에서 `{"ok": true}`가 나오면 준비된 것입니다.
- 포트는 환경 변수 `LINK_HELPER_PORT`로 바꿀 수 있고, 웹 쪽 주소는 `src/main/webapp/WEB-INF/import/arknights.properties`의 `link.url`입니다. 둘이 같아야 합니다.
- 연동 화면에서 이메일과 인증 코드는 시연하는 사람이 직접 입력합니다. 도우미가 꺼져 있으면 화면에 안내 문구가 나옵니다.
- 자세한 내용은 [link-helper/README.md](link-helper/README.md)를 보세요.

### 4. 시연 순서
순서와 말할 내용은 [docs/04_presentation/시연_순서.md](docs/04_presentation/시연_순서.md)에 있습니다. 큰 흐름은 배너 목록과 출현 목록 → 시뮬레이터(10회 뽑기, 시작 상태) → 확률 계산 → 재화 플래너(무과금과 패키지 비교) → 관리자(규칙, 데이터 가져오기)입니다.

## DB 준비

`docs/02_database/`의 스크립트를 차례로 실행합니다: `계정_생성.sql`(윈도우, SYSDBA) → `테이블_생성.sql` → `기본_데이터.sql` → `테이블_생성_2차.sql`. 2026-12-05 이전에 만든 DB를 지우지 않고 쓰려면 `변경_한정_보장.sql`을 한 번 실행합니다.

## 데이터 출처와 저작권

- 게임 데이터: [ArknightsAssets/ArknightsGamedata](https://github.com/ArknightsAssets/ArknightsGamedata)
- 배너의 픽업과 출현 목록: [PRTS](https://prts.wiki)(CC BY-NC-SA)
- 배너 그림: 한국 서버 게임 공지, 한국 공지에 없는 배너는 중국 서버 공지 그림([PRTS](https://prts.wiki) 수집, CC BY-NC-SA)
- 캐릭터·재화 이미지: 게임 리소스를 공개해 둔 GitHub 저장소(주소는 `src/main/webapp/WEB-INF/import/arknights.properties`)
- 이미지 파일은 서버의 이미지 폴더에만 두고 저장소에는 올리지 않습니다.
- 게임 이름, 캐릭터, 이미지의 저작권은 게임 회사에 있으며, 이 프로젝트는 비공식 팬 프로젝트입니다.

## 자료와 작성 위치
|위치|용도|
|--|--|
|guides/커밋메시지_정책.md|커밋 메세지 정책 정리|
|guides/고객_요청사항.md|고객 요구사항 정리|
|docs/README.md|docs 폴더 문서 안내|
|docs/01_requirements/요구사항_목록.md|요구사항 ID와 이름 목록, 고객 요청 반영 확인|
|docs/01_requirements/요구사항명세_기능.md|기능 요구사항 상세|
|docs/01_requirements/요구사항명세_비기능.md|비기능 요구사항 상세와 개발 환경|
|docs/01_requirements/기능명세서.md|기능을 동작 단위로 나눈 기능명세서|
|docs/02_database/테이블_도출.md|DB 설계 원칙, 테이블 목록, 요구사항과 테이블 연결|
|docs/02_database/ERD.md|테이블 관계도|
|docs/02_database/테이블_정의서.md|컬럼별 테이블 정의와 규칙 모델 예시|
|docs/02_database/계정_생성.sql|프로젝트 전용 DB 계정(PICKUP) 생성(윈도우용)|
|docs/02_database/테이블_생성.sql|1차 구현 범위 테이블 20개와 인덱스 생성|
|docs/02_database/기본_데이터.sql|명일방주 설정값, 캐릭터와 출현 풀, 시험용 배너|
|docs/02_database/테이블_생성_2차.sql|2차 구현 테이블 21개 생성|
|docs/03_implementation/URI_정보.md|기능별 URI, 컨트롤러, 화면(JSP) 목록|
|docs/03_implementation/클래스_다이어그램.drawio|뽑기 요청이 지나가는 핵심 클래스|
|docs/03_implementation/전체_클래스_다이어그램.drawio|전체 클래스(패키지별)|
|docs/02_database/시연_데이터.sql|시연용 정기 수입·패키지·이벤트 보상 예시 데이터|
|docker/README.md|맥북 Docker 개발 환경(Oracle, Tomcat) 실행 방법|
