# 말말카페 — AI 음성인식 키오스크

말로 주문하면 AI가 메뉴 추천·주문을 처리하는 카페 키오스크 (React + Spring Boot + MySQL + Gemini)

## 로컬 실행 (처음 한 번)

준비물: **MySQL 8**, **JDK 17+**, **Maven**, **Node.js 20.19+**

```powershell
# 1) 로컬 DB 생성 + 비밀 설정 파일 생성 (MySQL root 비밀번호 입력)
powershell -ExecutionPolicy Bypass -File Backend\db\setup-local.ps1
#    macOS/Linux:  bash Backend/db/setup-local.sh

# 2) 백엔드 실행 → 첫 실행 때 DB 마이그레이션(Flyway)으로 테이블 + 메뉴 42개 자동 생성
cd Backend
mvn spring-boot:run

# 3) 프론트 실행 (새 터미널, 프로젝트 루트)
npm install
npm run dev
```

- 키오스크: http://localhost:5173 (음성 주문은 **Chrome** 에서)
- 관리자: http://localhost:5173/admin (로컬 기본 계정 `admin` / `admin1234`)
- AI 메뉴 추천: `Backend/application-local-secret.yml` 의 `gemini.api.key` 에 Gemini API 키 입력

## pull 받은 뒤

DB 구조나 메뉴가 바뀐 경우에도 **백엔드만 재시작**하면 새 마이그레이션(`Backend/src/main/resources/db/migration/V*.sql`)이 자동 적용됩니다.

DB를 바꿀 때는 기존 `V1`, `V2` 파일을 고치지 말고 `V3__설명.sql` 처럼 **새 파일을 추가**하세요.

## 더 보기

- DB 마이그레이션 규칙, 교내 서버 배포, mysqldump 백업/복원, 환경변수: [Backend/DEPLOY.md](Backend/DEPLOY.md)
- 신용카드 결제: 기본은 시연용 모의 결제(`VITE_PAYMENT_MODE=demo`), 토스 테스트 결제창은 `VITE_PAYMENT_MODE=toss` + `VITE_TOSS_CLIENT_KEY`
