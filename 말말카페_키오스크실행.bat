@echo off
chcp 65001 > nul
REM ==========================================================
REM  말말카페 키오스크 실행 (전시회용)
REM  - 주소창 없는 크롬 앱 창으로 https://localhost:5173 을 엽니다
REM  - 전용 프로필(--user-data-dir)이라 일반 크롬 창이 열려 있어도 별도 앱 창으로 뜹니다
REM  - 먼저 백엔드(mvn spring-boot:run)와 프론트(npm run dev)가 실행 중이어야 합니다
REM ==========================================================
echo 말말카페 키오스크를 실행합니다...
start "" chrome --app=https://localhost:5173 --user-data-dir="%LOCALAPPDATA%\MalmalCafeKiosk"
