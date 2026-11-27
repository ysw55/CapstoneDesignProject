-- =====================================================================
-- 말말카페 DB 생성 (최초 1회, root 로 실행)
--   로컬    : malmalcafe_local (이 파일 그대로)
--   교내서버: 이름만 바꿔 사용 (예: malmalcafe) — 아래 '교내 서버용' 주석 참고
-- 테이블·메뉴 데이터는 백엔드 기동 시 Flyway 마이그레이션(db/migration/V*.sql)이 자동 생성
-- 팀원 로컬 세팅은 이 파일 대신 setup-local.ps1 / setup-local.sh 사용 권장
-- =====================================================================

CREATE DATABASE IF NOT EXISTS malmalcafe_local
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

SHOW DATABASES;

-- ---------------------------------------------------------------------
-- 교내 서버용 (root 대신 앱 전용 계정 사용 권장). 비밀번호를 바꿔서 실행:
-- CREATE DATABASE IF NOT EXISTS malmalcafe CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- CREATE USER IF NOT EXISTS 'malmal'@'%' IDENTIFIED BY '<강한_비밀번호>';
-- GRANT ALL PRIVILEGES ON malmalcafe.* TO 'malmal'@'%';
-- FLUSH PRIVILEGES;
-- ---------------------------------------------------------------------
