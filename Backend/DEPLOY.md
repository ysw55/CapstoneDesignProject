# 말말카페 DB·백엔드 실행 / 교내 서버 이식 가이드

## 구성

| 파일 | 역할 |
|---|---|
| `Backend/db/setup-local.ps1` / `setup-local.sh` | **팀원용 1회 셋업**: 로컬 DB 생성 + 비밀 설정 파일 생성 |
| `Backend/db/00_create_database.sql` | DB 생성 SQL (수동 실행용, 교내용 예시 주석 포함) |
| `src/main/resources/db/migration/V1__create_tables.sql` | **Flyway 마이그레이션**: 테이블 `menu`, `order_record`, `admin` |
| `src/main/resources/db/migration/V2__insert_menus.sql` | **Flyway 마이그레이션**: 원래 메뉴 42개 |
| `application.yml` | 공통 설정 (Flyway 포함) |
| `application-local.yml` | 로컬: `localhost:3306/malmalcafe_local`, root (비밀번호는 secret 파일) |
| `Backend/application-local-secret.yml` | 로컬 비밀번호·API 키 — **gitignore**, 템플릿은 `application-local-secret.example.yml` |
| `application-prod.yml` | 교내 서버 템플릿 — 전부 환경변수 |
| `docker-compose.yml`, `Caddyfile`, `.env.example` | 교내 서버를 Docker로 올릴 때 |
| 루트 `.env.development` / `.env.production` | 프론트가 호출할 API 주소, 카드 결제 방식 |

## DB 마이그레이션 (Flyway)

백엔드가 기동할 때 Flyway 가 `db/migration` 에서 **아직 적용 안 된 `V*.sql` 만** 순서대로 1회씩 실행하고
`flyway_schema_history` 테이블에 기록합니다.

- 빈 DB → 테이블 + 메뉴 42개 자동 생성, 관리자 계정은 `ADMIN_USERNAME`/`ADMIN_PASSWORD`(로컬 기본 admin/admin1234)로 생성
- Flyway 도입 전에 만든 DB → 기존 데이터·재고·주문 기록·관리자 계정을 유지한 채 적용 (baseline)

**스키마·메뉴를 바꿀 때 규칙**
1. 이미 커밋된 `V1`, `V2` 는 **절대 수정하지 않기** (수정하면 다른 사람 DB에서 checksum 오류로 기동 실패)
2. 다음 번호로 새 파일 추가: 예) `V3__add_menu_description.sql`
3. 커밋·푸시 → 팀원은 **pull 후 백엔드만 재시작**하면 자동 반영

---

## 1. 로컬 실행 (팀원 최초 세팅)

준비물: MySQL 8, JDK 17+, Maven, Node.js 20.19+

```powershell
# 1) 로컬 DB 생성 + 비밀 설정 파일 생성 (프로젝트 루트에서, MySQL root 비밀번호 입력)
powershell -ExecutionPolicy Bypass -File Backend\db\setup-local.ps1
#    macOS/Linux:  bash Backend/db/setup-local.sh

# 2) 백엔드 (8081) — 첫 실행 때 Flyway 가 테이블 + 메뉴 42개 생성
cd Backend; mvn spring-boot:run

# 3) 프론트 (5173) — 새 터미널, 프로젝트 루트에서
npm install; npm run dev
```
- 키오스크 http://localhost:5173 (마이크는 Chrome) · 관리자 http://localhost:5173/admin (admin / admin1234)
- 확인 쿼리: `SELECT version, description FROM malmalcafe_local.flyway_schema_history;` → 1, 2
- AI 메뉴 추천: `Backend/application-local-secret.yml` 의 `gemini.api.key` 에 키 입력

---

## 2. 교내 서버 배포

### A. Docker Compose (MySQL + 백엔드 + Caddy 한 번에)
```bash
npm ci && npm run build              # 프로젝트 루트: dist/ 생성
cd Backend && cp .env.example .env   # 비밀번호·키·주소 채우기
docker compose up -d --build
docker compose logs -f backend       # "Successfully applied 2 migrations" / "Started KioskApplication" 확인
```

### B. 학교에서 MySQL을 따로 주는 경우 (코드 수정 없이 환경변수만)
```bash
cd Backend && mvn -DskipTests package
export SPRING_PROFILES_ACTIVE=prod
export DB_URL='jdbc:mysql://<교내DB주소>:3306/malmalcafe?serverTimezone=Asia/Seoul&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true'
export DB_USERNAME=malmal DB_PASSWORD='...'
export TOSS_SECRET_KEY='test_sk_...' CORS_ALLOWED_ORIGINS='https://<서비스주소>'
export ADMIN_USERNAME=admin ADMIN_PASSWORD='...'    # admin 테이블이 비어 있을 때만 사용
export GEMINI_API_KEY='...'
java -jar target/kiosk-0.0.1-SNAPSHOT.jar
```
프론트는 `npm run build` 결과 `dist/` 를 웹서버로 서비스하고 `/api/` 를 `localhost:8081` 로 프록시합니다.
(SPA라서 없는 경로는 `index.html` 로 돌려줘야 `/admin` 이 열립니다.)

> 마이크(음성 인식)와 토스 결제는 **HTTPS 또는 localhost** 에서만 동작합니다. 교내 서버 도메인·인증서를 확인하세요.

---

## 3. mysqldump 백업 / 복원

재고·주문 기록·관리자 계정까지 옮길 때 사용합니다. (메뉴만 필요하면 빈 DB에 백엔드를 띄우면 자동 생성)
덤프에는 `flyway_schema_history` 도 포함되므로, 복원한 DB에서도 마이그레이션 이력이 이어집니다.

```powershell
$bin = "C:\Program Files\MySQL\MySQL Server 8.0\bin"

# 백업 (로컬)
& "$bin\mysqldump.exe" -u root -p --single-transaction --routines --no-tablespaces `
  --default-character-set=utf8mb4 malmalcafe_local --result-file=malmalcafe_backup.sql

# 복원 (로컬, 대상 DB가 먼저 있어야 함)
& "$bin\mysql.exe" -u root -p --default-character-set=utf8mb4 malmalcafe_local -e "source malmalcafe_backup.sql"
```

```bash
# 교내 서버로 복원 (일반 MySQL)
mysql -u malmal -p --default-character-set=utf8mb4 malmalcafe < malmalcafe_backup.sql

# 교내 서버 Docker MySQL 로 복원 / 백업
docker exec -i malmal_db sh -c 'mysql -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" malmalcafe' < malmalcafe_backup.sql
docker exec malmal_db sh -c 'mysqldump -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" --single-transaction --no-tablespaces malmalcafe' > malmalcafe_backup.sql
```

### 초기 상태로 되돌리기
```sql
-- 재고 50, 주문 기록 삭제
UPDATE menu SET stock = 50;
TRUNCATE TABLE order_record;
```
DB를 처음부터 다시 만들려면 `DROP DATABASE malmalcafe_local;` → setup-local 스크립트 → 백엔드 재시작.

---

## 4. 환경변수

| 변수 | local | prod |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `local`(기본) | `prod` |
| `DB_URL` | localhost:3306/malmalcafe_local | **필수** |
| `DB_USERNAME` / `DB_PASSWORD` | secret 파일 | **필수** |
| `TOSS_SECRET_KEY` | 공개 테스트 키 | **필수** |
| `CORS_ALLOWED_ORIGINS` | localhost:5173 등 | **필수** |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` | admin / admin1234 (admin 테이블이 빌 때만) | 최초 1회 |
| `GEMINI_API_KEY` | secret 파일 (없으면 AI 추천만 실패) | 권장 |
| `SERVER_PORT` | 8081 | 8081 |
| `DB_MIGRATION_ENABLED` | true | true (`false`면 Flyway 자동 마이그레이션 끔) |
| `VITE_API_BASE_URL` (프론트 빌드) | http://localhost:8081 | 비움(같은 도메인 `/api`) |
| `VITE_PAYMENT_MODE` (프론트 빌드) | demo | demo(시연) 또는 toss |
| `VITE_TOSS_CLIENT_KEY` (프론트 빌드) | toss 모드에서만 필요 | toss 모드에서만 필요 |
