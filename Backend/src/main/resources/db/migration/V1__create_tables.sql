-- 말말카페 테이블 정의 (MySQL 8)
-- 근거: 로컬에 남아 있던 원본 DB(malmal_db, 2026-06-18 JPA 자동 생성) 구조 + 현재 엔티티
-- [Flyway 마이그레이션 V1] 백엔드 기동 시 자동 적용, DB당 1회만 실행됨 (flyway_schema_history 에 기록)
-- 이미 테이블이 있는 DB에서도 안전하도록 IF NOT EXISTS 사용
-- ※ 한 번 적용된 마이그레이션 파일은 수정 금지 → 변경은 V3__설명.sql 처럼 새 파일로 추가

CREATE TABLE IF NOT EXISTS menu (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    name            VARCHAR(255) NOT NULL,
    price           BIGINT       NOT NULL,
    type            VARCHAR(255) NOT NULL COMMENT 'HOT | ICE | BOTH | NONE(디저트 등 온도 옵션 없음)',
    img             VARCHAR(255)          COMMENT '프론트 public 기준 이미지 경로 (/images/xxx.png)',
    category        VARCHAR(255) NOT NULL COMMENT 'set | signature | caffeine | noncoffee | ade | dessert | tea',
    component_names VARCHAR(255)          COMMENT '세트 메뉴 구성 단품 이름(쉼표 구분). 재고 차감에 사용',
    stock           INT          NOT NULL DEFAULT 50,
    PRIMARY KEY (id),
    UNIQUE KEY uk_menu_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS order_record (
    id              BIGINT      NOT NULL AUTO_INCREMENT,
    total_amount    INT         NOT NULL,
    created_at      DATETIME(6) NOT NULL,
    cart_items_json TEXT                 COMMENT '주문 당시 장바구니(JSON 배열: name, count, price, options ...)',
    PRIMARY KEY (id),
    KEY idx_order_record_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 관리자(/admin) 로그인 계정. 원본 DB에 존재하던 테이블
-- 계정은 SQL에 넣지 않음: 비어 있으면 백엔드가 ADMIN_USERNAME / ADMIN_PASSWORD 설정값으로 1개 생성
CREATE TABLE IF NOT EXISTS admin (
    id       BIGINT       NOT NULL AUTO_INCREMENT,
    username VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_admin_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
