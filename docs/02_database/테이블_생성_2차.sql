-- 픽업 플래너 2차 구현 테이블 (21개)
-- 근거 문서 : 테이블_도출.md (구현 단계), 테이블_정의서.md 1.5, 1.6
-- 실행 계정 : PICKUP (접속 서비스 FREEPDB1), 테이블_생성.sql 을 먼저 실행해야 한다
-- 실행 방법 : SQL Developer 는 "스크립트 실행(F5)"
-- 주의      : 다시 실행하면 2차 테이블만 지우고 새로 만든다(회원 기록·계획·수입 데이터가 지워진다).
--             1차 테이블(게임, 배너, 캐릭터, 규칙, 회원 계정 등)의 데이터는 그대로이다.

WHENEVER SQLERROR EXIT SQL.SQLCODE

BEGIN
  IF USER <> 'PICKUP' THEN
    RAISE_APPLICATION_ERROR(-20001, 'PICKUP 계정으로 접속해서 실행하세요. 현재 계정: ' || USER);
  END IF;
END;
/

DROP TABLE IF EXISTS member_currency      CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS plan_product         CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS plan_package         CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS plan_event           CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS plan_target          CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS plan_currency        CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS plan                 CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS sim_result           CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS sim_record           CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS banner_obtained      CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS banner_guarantee_use CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS banner_progress      CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS pity_state           CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS currency_product     CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS package_item         CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS package_schedule     CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS package              CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS event_reward         CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS event_schedule       CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS game_event           CASCADE CONSTRAINTS PURGE;
DROP TABLE IF EXISTS income               CASCADE CONSTRAINTS PURGE;

-- ------------------------------------------------------------
-- 수입·이벤트·상품
-- ------------------------------------------------------------
CREATE TABLE income (
  income_id   NUMBER GENERATED ALWAYS AS IDENTITY,
  game_id     NUMBER             NOT NULL,
  currency_id NUMBER             NOT NULL,
  name        VARCHAR2(100 CHAR) NOT NULL,
  amount      NUMBER             NOT NULL,
  period_type VARCHAR2(10)       NOT NULL,
  start_date  DATE               NOT NULL,
  end_date    DATE,
  active      CHAR(1)            DEFAULT 'Y' NOT NULL,
  CONSTRAINT pk_income PRIMARY KEY (income_id),
  CONSTRAINT fk_income_game FOREIGN KEY (game_id) REFERENCES game (game_id),
  CONSTRAINT fk_income_currency FOREIGN KEY (currency_id) REFERENCES currency (currency_id),
  CONSTRAINT ck_income_amount CHECK (amount >= 0),
  CONSTRAINT ck_income_period CHECK (period_type IN ('DAILY', 'WEEKLY', 'MONTHLY')),
  CONSTRAINT ck_income_dates CHECK (end_date >= start_date),
  CONSTRAINT ck_income_active CHECK (active IN ('Y', 'N'))
);

CREATE TABLE game_event (
  event_id    NUMBER GENERATED ALWAYS AS IDENTITY,
  game_id     NUMBER             NOT NULL,
  external_id VARCHAR2(100 CHAR),
  name        VARCHAR2(200 CHAR) NOT NULL,
  status      VARCHAR2(10)       NOT NULL,
  CONSTRAINT pk_game_event PRIMARY KEY (event_id),
  CONSTRAINT fk_event_game FOREIGN KEY (game_id) REFERENCES game (game_id),
  CONSTRAINT ck_event_status CHECK (status IN ('PENDING', 'ACTIVE', 'INACTIVE'))
);

CREATE UNIQUE INDEX uq_event_external ON game_event
  (CASE WHEN external_id IS NOT NULL THEN game_id END, external_id);

CREATE TABLE event_schedule (
  event_id  NUMBER    NOT NULL,
  server_id NUMBER    NOT NULL,
  start_at  TIMESTAMP NOT NULL,
  end_at    TIMESTAMP NOT NULL,
  confirmed CHAR(1)   DEFAULT 'N' NOT NULL,
  CONSTRAINT pk_event_schedule PRIMARY KEY (event_id, server_id),
  CONSTRAINT fk_esch_event FOREIGN KEY (event_id) REFERENCES game_event (event_id) ON DELETE CASCADE,
  CONSTRAINT fk_esch_server FOREIGN KEY (server_id) REFERENCES server (server_id),
  CONSTRAINT ck_esch_period CHECK (end_at >= start_at),
  CONSTRAINT ck_esch_confirmed CHECK (confirmed IN ('Y', 'N'))
);

CREATE TABLE event_reward (
  event_id    NUMBER NOT NULL,
  currency_id NUMBER NOT NULL,
  amount      NUMBER NOT NULL,
  CONSTRAINT pk_event_reward PRIMARY KEY (event_id, currency_id),
  CONSTRAINT fk_reward_event FOREIGN KEY (event_id) REFERENCES game_event (event_id) ON DELETE CASCADE,
  CONSTRAINT fk_reward_currency FOREIGN KEY (currency_id) REFERENCES currency (currency_id),
  CONSTRAINT ck_reward_amount CHECK (amount >= 0)
);

CREATE TABLE package (
  package_id     NUMBER GENERATED ALWAYS AS IDENTITY,
  game_id        NUMBER             NOT NULL,
  event_id       NUMBER,
  name           VARCHAR2(200 CHAR) NOT NULL,
  kind           VARCHAR2(10)       NOT NULL,
  price          NUMBER             NOT NULL,
  purchase_limit NUMBER,
  status         VARCHAR2(10)       NOT NULL,
  CONSTRAINT pk_package PRIMARY KEY (package_id),
  CONSTRAINT fk_package_game FOREIGN KEY (game_id) REFERENCES game (game_id),
  CONSTRAINT fk_package_event FOREIGN KEY (event_id) REFERENCES game_event (event_id),
  CONSTRAINT ck_package_kind CHECK (kind IN ('LIMITED', 'PERMANENT')),
  CONSTRAINT ck_package_price CHECK (price >= 0),
  CONSTRAINT ck_package_limit CHECK (purchase_limit > 0),
  CONSTRAINT ck_package_status CHECK (status IN ('PENDING', 'ACTIVE', 'INACTIVE'))
);

-- 상시 패키지만 end_at 을 비울 수 있다(입력 화면에서 검사한다)
CREATE TABLE package_schedule (
  package_id NUMBER    NOT NULL,
  server_id  NUMBER    NOT NULL,
  start_at   TIMESTAMP NOT NULL,
  end_at     TIMESTAMP,
  confirmed  CHAR(1)   DEFAULT 'N' NOT NULL,
  CONSTRAINT pk_package_schedule PRIMARY KEY (package_id, server_id),
  CONSTRAINT fk_psch_package FOREIGN KEY (package_id) REFERENCES package (package_id) ON DELETE CASCADE,
  CONSTRAINT fk_psch_server FOREIGN KEY (server_id) REFERENCES server (server_id),
  CONSTRAINT ck_psch_period CHECK (end_at >= start_at),
  CONSTRAINT ck_psch_confirmed CHECK (confirmed IN ('Y', 'N'))
);

CREATE TABLE package_item (
  package_id  NUMBER NOT NULL,
  currency_id NUMBER NOT NULL,
  amount      NUMBER NOT NULL,
  CONSTRAINT pk_package_item PRIMARY KEY (package_id, currency_id),
  CONSTRAINT fk_item_package FOREIGN KEY (package_id) REFERENCES package (package_id) ON DELETE CASCADE,
  CONSTRAINT fk_item_currency FOREIGN KEY (currency_id) REFERENCES currency (currency_id),
  CONSTRAINT ck_package_item_amount CHECK (amount >= 0)
);

CREATE TABLE currency_product (
  product_id  NUMBER GENERATED ALWAYS AS IDENTITY,
  game_id     NUMBER             NOT NULL,
  currency_id NUMBER             NOT NULL,
  name        VARCHAR2(100 CHAR) NOT NULL,
  price       NUMBER             NOT NULL,
  amount      NUMBER             NOT NULL,
  active      CHAR(1)            DEFAULT 'Y' NOT NULL,
  CONSTRAINT pk_currency_product PRIMARY KEY (product_id),
  CONSTRAINT fk_product_game FOREIGN KEY (game_id) REFERENCES game (game_id),
  CONSTRAINT fk_product_currency FOREIGN KEY (currency_id) REFERENCES currency (currency_id),
  CONSTRAINT ck_product_amount CHECK (price >= 0 AND amount >= 0),
  CONSTRAINT ck_product_active CHECK (active IN ('Y', 'N'))
);

-- ------------------------------------------------------------
-- 회원 데이터 (회원이 탈퇴하면 함께 지운다, Data-004)
-- ------------------------------------------------------------
CREATE TABLE pity_state (
  member_id     NUMBER    NOT NULL,
  pity_group_id NUMBER    NOT NULL,
  miss_count    NUMBER    NOT NULL,
  updated_at    TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
  CONSTRAINT pk_pity_state PRIMARY KEY (member_id, pity_group_id),
  CONSTRAINT fk_pstate_member FOREIGN KEY (member_id) REFERENCES member (member_id) ON DELETE CASCADE,
  CONSTRAINT fk_pstate_group FOREIGN KEY (pity_group_id) REFERENCES pity_group (pity_group_id) ON DELETE CASCADE,
  CONSTRAINT ck_pstate_miss CHECK (miss_count >= 0)
);

CREATE TABLE banner_progress (
  member_id  NUMBER    NOT NULL,
  banner_id  NUMBER    NOT NULL,
  pull_count NUMBER    NOT NULL,
  miss_count NUMBER    DEFAULT 0 NOT NULL,
  updated_at TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
  CONSTRAINT pk_banner_progress PRIMARY KEY (member_id, banner_id),
  CONSTRAINT fk_prog_member FOREIGN KEY (member_id) REFERENCES member (member_id) ON DELETE CASCADE,
  CONSTRAINT fk_prog_banner FOREIGN KEY (banner_id) REFERENCES banner (banner_id),
  CONSTRAINT ck_prog_count CHECK (pull_count >= 0 AND miss_count >= 0)
);

-- since_target : TARGET_REPEAT 보장에서 대상을 마지막으로 얻은 뒤 뽑은 횟수
-- 규칙을 고치면 보장 행을 새로 만들 수 있어 guarantee_id 는 함께 지운다
CREATE TABLE banner_guarantee_use (
  member_id    NUMBER NOT NULL,
  banner_id    NUMBER NOT NULL,
  guarantee_id NUMBER NOT NULL,
  used_count   NUMBER DEFAULT 0 NOT NULL,
  since_target NUMBER DEFAULT 0 NOT NULL,
  CONSTRAINT pk_banner_guarantee_use PRIMARY KEY (member_id, banner_id, guarantee_id),
  CONSTRAINT fk_guse_member FOREIGN KEY (member_id) REFERENCES member (member_id) ON DELETE CASCADE,
  CONSTRAINT fk_guse_banner FOREIGN KEY (banner_id) REFERENCES banner (banner_id),
  CONSTRAINT fk_guse_guarantee FOREIGN KEY (guarantee_id) REFERENCES rule_guarantee (guarantee_id) ON DELETE CASCADE,
  CONSTRAINT ck_guse_count CHECK (used_count >= 0 AND since_target >= 0)
);

-- 회원이 배너에서 얻은 캐릭터. 픽업 보장 판정과 획득 목록에 쓴다(기록을 지워도 남는다).
CREATE TABLE banner_obtained (
  member_id     NUMBER  NOT NULL,
  banner_id     NUMBER  NOT NULL,
  character_id  NUMBER  NOT NULL,
  is_pickup     CHAR(1) NOT NULL,
  obtain_count  NUMBER  NOT NULL,
  first_pull_no NUMBER  NOT NULL,
  CONSTRAINT pk_banner_obtained PRIMARY KEY (member_id, banner_id, character_id),
  CONSTRAINT fk_obt_member FOREIGN KEY (member_id) REFERENCES member (member_id) ON DELETE CASCADE,
  CONSTRAINT fk_obt_banner FOREIGN KEY (banner_id) REFERENCES banner (banner_id),
  CONSTRAINT fk_obt_character FOREIGN KEY (character_id) REFERENCES game_character (character_id),
  CONSTRAINT ck_obt_pickup CHECK (is_pickup IN ('Y', 'N')),
  CONSTRAINT ck_obt_count CHECK (obtain_count >= 0)
);

-- 회원의 보유 재화. usage_code : SIM = 시뮬레이터(뽑으면 줄어든다), CALC = 확률 계산·플래너
CREATE TABLE member_currency (
  member_id   NUMBER       NOT NULL,
  usage_code  VARCHAR2(10) NOT NULL,
  currency_id NUMBER       NOT NULL,
  amount      NUMBER       NOT NULL,
  updated_at  TIMESTAMP    DEFAULT SYSTIMESTAMP NOT NULL,
  CONSTRAINT pk_member_currency PRIMARY KEY (member_id, usage_code, currency_id),
  CONSTRAINT fk_mcur_member FOREIGN KEY (member_id) REFERENCES member (member_id) ON DELETE CASCADE,
  CONSTRAINT fk_mcur_currency FOREIGN KEY (currency_id) REFERENCES currency (currency_id) ON DELETE CASCADE,
  CONSTRAINT ck_mcur_usage CHECK (usage_code IN ('SIM', 'CALC')),
  CONSTRAINT ck_mcur_amount CHECK (amount >= 0)
);

CREATE TABLE sim_record (
  record_id        NUMBER GENERATED ALWAYS AS IDENTITY,
  member_id        NUMBER       NOT NULL,
  game_id          NUMBER       NOT NULL,
  banner_id        NUMBER       NOT NULL,
  drawn_at         TIMESTAMP    DEFAULT SYSTIMESTAMP NOT NULL,
  pull_count       NUMBER       NOT NULL,
  start_miss_count NUMBER       NOT NULL,
  start_pull_count NUMBER       NOT NULL,
  mode_code        VARCHAR2(10) NOT NULL,
  CONSTRAINT pk_sim_record PRIMARY KEY (record_id),
  CONSTRAINT fk_record_member FOREIGN KEY (member_id) REFERENCES member (member_id) ON DELETE CASCADE,
  CONSTRAINT fk_record_game FOREIGN KEY (game_id) REFERENCES game (game_id),
  CONSTRAINT fk_record_banner FOREIGN KEY (banner_id) REFERENCES banner (banner_id),
  CONSTRAINT ck_record_mode CHECK (mode_code IN ('FREE', 'OWN'))
);

CREATE INDEX ix_record_member_time ON sim_record (member_id, drawn_at);

CREATE TABLE sim_result (
  record_id    NUMBER  NOT NULL,
  seq          NUMBER  NOT NULL,
  character_id NUMBER  NOT NULL,
  rarity_id    NUMBER  NOT NULL,
  is_pickup    CHAR(1) NOT NULL,
  CONSTRAINT pk_sim_result PRIMARY KEY (record_id, seq),
  CONSTRAINT fk_result_record FOREIGN KEY (record_id) REFERENCES sim_record (record_id) ON DELETE CASCADE,
  CONSTRAINT fk_result_character FOREIGN KEY (character_id) REFERENCES game_character (character_id),
  CONSTRAINT fk_result_rarity FOREIGN KEY (rarity_id) REFERENCES rarity (rarity_id),
  CONSTRAINT ck_result_pickup CHECK (is_pickup IN ('Y', 'N'))
);

CREATE TABLE plan (
  plan_id          NUMBER GENERATED ALWAYS AS IDENTITY,
  member_id        NUMBER      NOT NULL,
  game_id          NUMBER      NOT NULL,
  banner_id        NUMBER      NOT NULL,
  name             VARCHAR2(100 CHAR),
  target_basis     VARCHAR2(5) NOT NULL,
  include_income   CHAR(1)     DEFAULT 'Y' NOT NULL,
  include_events   CHAR(1)     DEFAULT 'Y' NOT NULL,
  include_packages CHAR(1)     DEFAULT 'N' NOT NULL,
  miss_count       NUMBER      DEFAULT 0 NOT NULL,
  pull_count       NUMBER      DEFAULT 0 NOT NULL,
  created_at       TIMESTAMP   DEFAULT SYSTIMESTAMP NOT NULL,
  CONSTRAINT pk_plan PRIMARY KEY (plan_id),
  CONSTRAINT fk_plan_member FOREIGN KEY (member_id) REFERENCES member (member_id) ON DELETE CASCADE,
  CONSTRAINT fk_plan_game FOREIGN KEY (game_id) REFERENCES game (game_id),
  CONSTRAINT fk_plan_banner FOREIGN KEY (banner_id) REFERENCES banner (banner_id),
  CONSTRAINT ck_plan_basis CHECK (target_basis IN ('START', 'END')),
  CONSTRAINT ck_plan_flags CHECK (include_income IN ('Y', 'N') AND include_events IN ('Y', 'N') AND include_packages IN ('Y', 'N')),
  CONSTRAINT ck_plan_counts CHECK (miss_count >= 0 AND pull_count >= 0)
);

CREATE TABLE plan_currency (
  plan_id     NUMBER NOT NULL,
  currency_id NUMBER NOT NULL,
  amount      NUMBER NOT NULL,
  CONSTRAINT pk_plan_currency PRIMARY KEY (plan_id, currency_id),
  CONSTRAINT fk_pcur_plan FOREIGN KEY (plan_id) REFERENCES plan (plan_id) ON DELETE CASCADE,
  CONSTRAINT fk_pcur_currency FOREIGN KEY (currency_id) REFERENCES currency (currency_id),
  CONSTRAINT ck_pcur_amount CHECK (amount >= 0)
);

CREATE TABLE plan_target (
  plan_id      NUMBER NOT NULL,
  character_id NUMBER NOT NULL,
  CONSTRAINT pk_plan_target PRIMARY KEY (plan_id, character_id),
  CONSTRAINT fk_ptar_plan FOREIGN KEY (plan_id) REFERENCES plan (plan_id) ON DELETE CASCADE,
  CONSTRAINT fk_ptar_character FOREIGN KEY (character_id) REFERENCES game_character (character_id)
);

CREATE TABLE plan_event (
  plan_id  NUMBER NOT NULL,
  event_id NUMBER NOT NULL,
  CONSTRAINT pk_plan_event PRIMARY KEY (plan_id, event_id),
  CONSTRAINT fk_pevt_plan FOREIGN KEY (plan_id) REFERENCES plan (plan_id) ON DELETE CASCADE,
  CONSTRAINT fk_pevt_event FOREIGN KEY (event_id) REFERENCES game_event (event_id)
);

CREATE TABLE plan_package (
  plan_id    NUMBER NOT NULL,
  package_id NUMBER NOT NULL,
  quantity   NUMBER NOT NULL,
  CONSTRAINT pk_plan_package PRIMARY KEY (plan_id, package_id),
  CONSTRAINT fk_ppkg_plan FOREIGN KEY (plan_id) REFERENCES plan (plan_id) ON DELETE CASCADE,
  CONSTRAINT fk_ppkg_package FOREIGN KEY (package_id) REFERENCES package (package_id),
  CONSTRAINT ck_ppkg_qty CHECK (quantity >= 1)
);

CREATE TABLE plan_product (
  plan_id    NUMBER NOT NULL,
  product_id NUMBER NOT NULL,
  quantity   NUMBER NOT NULL,
  CONSTRAINT pk_plan_product PRIMARY KEY (plan_id, product_id),
  CONSTRAINT fk_pprd_plan FOREIGN KEY (plan_id) REFERENCES plan (plan_id) ON DELETE CASCADE,
  CONSTRAINT fk_pprd_product FOREIGN KEY (product_id) REFERENCES currency_product (product_id),
  CONSTRAINT ck_pprd_qty CHECK (quantity >= 1)
);

-- 확인: 21개 테이블이 나오면 성공
SELECT COUNT(*) AS table_count
  FROM user_tables
 WHERE table_name IN (
   'INCOME', 'GAME_EVENT', 'EVENT_SCHEDULE', 'EVENT_REWARD', 'PACKAGE', 'PACKAGE_SCHEDULE',
   'PACKAGE_ITEM', 'CURRENCY_PRODUCT', 'PITY_STATE', 'BANNER_PROGRESS', 'BANNER_GUARANTEE_USE',
   'BANNER_OBTAINED', 'SIM_RECORD', 'SIM_RESULT', 'PLAN', 'PLAN_CURRENCY', 'PLAN_TARGET',
   'PLAN_EVENT', 'PLAN_PACKAGE', 'PLAN_PRODUCT', 'MEMBER_CURRENCY');
