#!/usr/bin/env bash
# =====================================================================
# 말말카페 — Oracle Cloud(Ubuntu, Always Free ARM VM) 설치·실행 스크립트
#
# 처음 실행:
#   curl -fsSL https://raw.githubusercontent.com/ysw55/CapstoneDesignProject/main/Backend/deploy/oracle-setup.sh -o oracle-setup.sh
#   bash oracle-setup.sh            # 1회차: 설치 후 .env 를 만들고 멈춤 → .env 채우기
#   nano ~/CapstoneDesignProject/Backend/.env
#   bash oracle-setup.sh            # 2회차: 빌드 + 실행
#
# 코드 업데이트 후 재배포도 같은 명령(bash oracle-setup.sh)으로 합니다.
# 서버 전용 복사본이므로 GitHub 최신 코드로 덮어씁니다(.env 와 DB 데이터는 유지).
# =====================================================================
set -euo pipefail

REPO_URL="${REPO_URL:-https://github.com/ysw55/CapstoneDesignProject.git}"
BRANCH="${BRANCH:-main}"
APP_DIR="${APP_DIR:-$HOME/CapstoneDesignProject}"

echo "==> 1. Docker 설치 확인"
if ! command -v docker >/dev/null 2>&1; then
  sudo apt-get update -y
  sudo apt-get install -y curl git
  curl -fsSL https://get.docker.com | sudo sh
  sudo usermod -aG docker "$USER" || true
fi
command -v git >/dev/null 2>&1 || { sudo apt-get update -y && sudo apt-get install -y git; }

echo "==> 2. 서버 내부 방화벽(iptables)에서 80, 443 포트 열기"
for port in 80 443; do
  if ! sudo iptables -C INPUT -p tcp -m state --state NEW --dport "$port" -j ACCEPT 2>/dev/null; then
    sudo iptables -I INPUT 1 -p tcp -m state --state NEW --dport "$port" -j ACCEPT
  fi
done
if command -v netfilter-persistent >/dev/null 2>&1; then
  sudo netfilter-persistent save >/dev/null
else
  sudo DEBIAN_FRONTEND=noninteractive apt-get install -y iptables-persistent >/dev/null && sudo netfilter-persistent save >/dev/null
fi

echo "==> 3. 코드 내려받기 ($REPO_URL, $BRANCH)"
if [ -d "$APP_DIR/.git" ]; then
  git -C "$APP_DIR" fetch origin "$BRANCH"
  git -C "$APP_DIR" reset --hard "origin/$BRANCH"
else
  git clone --branch "$BRANCH" "$REPO_URL" "$APP_DIR"
fi

ENV_FILE="$APP_DIR/Backend/.env"
if [ ! -f "$ENV_FILE" ]; then
  cp "$APP_DIR/Backend/.env.example" "$ENV_FILE"
  echo
  echo "!! $ENV_FILE 를 만들었습니다. 값을 채운 뒤 이 스크립트를 다시 실행하세요:"
  echo "   nano $ENV_FILE"
  exit 0
fi

# .env 필수값 확인
set -a; . "$ENV_FILE"; set +a
missing=()
for v in SITE_ADDRESS MYSQL_ROOT_PASSWORD DB_USERNAME DB_PASSWORD ADMIN_USERNAME ADMIN_PASSWORD TOSS_SECRET_KEY CORS_ALLOWED_ORIGINS; do
  val="${!v:-}"
  if [ -z "$val" ] || [[ "$val" == change-me* ]]; then missing+=("$v"); fi
done
if [ ${#missing[@]} -gt 0 ]; then
  echo "!! .env 에 아직 채우지 않은 값이 있습니다: ${missing[*]}"
  echo "   nano $ENV_FILE"
  exit 1
fi

echo "==> 4. 예비 프론트 빌드 (https://$SITE_ADDRESS 에서 바로 열리는 화면)"
sudo docker run --rm -v "$APP_DIR":/app -w /app \
  -e VITE_API_BASE_URL= \
  -e VITE_PAYMENT_MODE="${VITE_PAYMENT_MODE:-toss}" \
  -e VITE_TOSS_CLIENT_KEY="${VITE_TOSS_CLIENT_KEY:-}" \
  node:20 sh -c "npm ci --no-audit --no-fund && npm run build"

echo "==> 5. MySQL + 백엔드 + Caddy(HTTPS) 실행"
cd "$APP_DIR/Backend"
sudo docker compose up -d --build

echo "==> 6. 백엔드 기동 대기"
for i in $(seq 1 60); do
  if sudo docker compose logs backend 2>/dev/null | grep -q "Started KioskApplication"; then
    echo "   백엔드 실행 완료"
    break
  fi
  sleep 5
done
sudo docker compose ps
echo
echo "완료. 확인:  https://$SITE_ADDRESS/api/menus   (메뉴 JSON)"
echo "로그:      cd $APP_DIR/Backend && sudo docker compose logs -f backend"
