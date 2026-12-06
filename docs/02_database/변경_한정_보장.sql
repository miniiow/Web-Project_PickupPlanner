-- 이미 만들어 둔 DB 에 한정 배너의 5배 가중치와 300회 추가 지급을 더한다. PICKUP 계정으로 한 번 실행한다(F5).
-- 테이블_생성.sql 과 기본_데이터.sql 을 새로 실행한 DB 에는 필요 없다.

ALTER TABLE banner_avail ADD (weight NUMBER(5,2) DEFAULT 1 NOT NULL CONSTRAINT ck_avail_weight CHECK (weight > 0));

ALTER TABLE rule_guarantee DROP CONSTRAINT ck_guarantee_kind;

ALTER TABLE rule_guarantee ADD CONSTRAINT ck_guarantee_kind CHECK (kind IN ('PICKUP_ONCE', 'TARGET_REPEAT', 'RARITY_BY', 'BONUS_ONCE'));

-- "한정 규칙"이 있는 DB 에만 들어간다.
INSERT INTO rule_guarantee (rule_id, seq, kind, trigger_count, rarity_id, distinct_from_prev, description)
SELECT r.rule_id, 1, 'BONUS_ONCE', 300, r.pity_rarity_id, 'N', '300회에 이 배너의 한정 6성(첫 번째 픽업) 1명 추가 지급(1회)'
FROM gacha_rule r
WHERE r.name = '한정 규칙' AND NOT EXISTS (SELECT 1 FROM rule_guarantee g WHERE g.rule_id = r.rule_id);

COMMIT;
