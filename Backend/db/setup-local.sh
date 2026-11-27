#!/usr/bin/env bash
# =====================================================================
# 말말카페 로컬 DB 준비 (macOS / Linux / Git Bash)
#   1) 로컬 MySQL 에 DB(malmalcafe_local) 생성
#   2) Backend/application-local-secret.yml (gitignore) 생성 — DB 접속 정보 저장
# 테이블·메뉴 데이터는 백엔드를 실행하면 Flyway 마이그레이션이 자동으로 만듭니다.
#
# 실행 (프로젝트 루트에서):  bash Backend/db/setup-local.sh
#   환경변수로 변경 가능: DB_USER=root DB_NAME=malmalcafe_local MYSQL_HOST=127.0.0.1 MYSQL_PORT=3306
# =====================================================================
set -euo pipefail
DB_USER="${DB_USER:-root}"
DB_NAME="${DB_NAME:-malmalcafe_local}"
MYSQL_HOST="${MYSQL_HOST:-127.0.0.1}"
MYSQL_PORT="${MYSQL_PORT:-3306}"
BACKEND_DIR="$(cd "$(dirname "$0")/.." && pwd)"

command -v mysql >/dev/null || { echo "mysql 클라이언트를 찾을 수 없습니다. MySQL 8 을 설치하세요."; exit 1; }

read -rsp "MySQL '$DB_USER' 비밀번호: " DB_PASS; echo
MYSQL_PWD="$DB_PASS" mysql -h "$MYSQL_HOST" -P "$MYSQL_PORT" -u "$DB_USER" --default-character-set=utf8mb4 -e \
  "CREATE DATABASE IF NOT EXISTS \`$DB_NAME\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; SHOW DATABASES LIKE '$DB_NAME';"

SECRET_FILE="$BACKEND_DIR/application-local-secret.yml"
if [ -f "$SECRET_FILE" ]; then
  echo "이미 있음 (덮어쓰지 않음): $SECRET_FILE"
else
  ESCAPED=$(printf '%s' "$DB_PASS" | sed 's/\\/\\\\/g; s/"/\\"/g')
  cat > "$SECRET_FILE" <<EOF
# 로컬 전용 비밀 설정 (git 에 올라가지 않음)
spring:
  datasource:
    url: "jdbc:mysql://${MYSQL_HOST}:${MYSQL_PORT}/${DB_NAME}?serverTimezone=Asia/Seoul&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true"
    username: "${DB_USER}"
    password: "${ESCAPED}"

# AI 메뉴 추천을 쓰려면 Gemini API 키 입력
# gemini:
#   api:
#     key: "발급받은_키"
EOF
  echo "생성: $SECRET_FILE"
fi

echo
echo "완료. 다음 순서로 실행하세요:"
echo "  cd Backend && mvn spring-boot:run   # 첫 실행 때 테이블 + 메뉴 42개 자동 생성"
echo "  npm install && npm run dev          # 프로젝트 루트, http://localhost:5173"
