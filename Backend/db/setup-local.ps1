# =====================================================================
# 말말카페 로컬 DB 준비 (Windows / PowerShell)
#   1) 로컬 MySQL 에 DB(malmalcafe_local) 생성
#   2) Backend/application-local-secret.yml (gitignore) 생성 — DB 접속 정보 저장
# 테이블·메뉴 데이터는 백엔드를 실행하면 Flyway 마이그레이션이 자동으로 만듭니다.
#
# 실행 (프로젝트 루트에서):
#   powershell -ExecutionPolicy Bypass -File Backend\db\setup-local.ps1
#   옵션: -DbUser root -DbName malmalcafe_local -MysqlHost 127.0.0.1 -MysqlPort 3306
# =====================================================================
param(
    [string]$DbUser = "root",
    [string]$DbName = "malmalcafe_local",
    [string]$MysqlHost = "127.0.0.1",
    [int]$MysqlPort = 3306
)
$ErrorActionPreference = "Stop"
$backendDir = Split-Path -Parent $PSScriptRoot

# mysql.exe 찾기 (PATH → 기본 설치 경로)
$mysql = (Get-Command mysql -ErrorAction SilentlyContinue).Source
if (-not $mysql) {
    $mysql = Get-ChildItem "C:\Program Files\MySQL\MySQL Server *\bin\mysql.exe" -ErrorAction SilentlyContinue |
             Sort-Object FullName -Descending | Select-Object -First 1 -ExpandProperty FullName
}
if (-not $mysql) { throw "mysql.exe 를 찾을 수 없습니다. MySQL 8 을 설치하거나 PATH 에 bin 폴더를 추가하세요." }
Write-Host "mysql: $mysql"

$secure = Read-Host "MySQL '$DbUser' 비밀번호" -AsSecureString
$plain = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure))

$env:MYSQL_PWD = $plain
try {
    & $mysql -h $MysqlHost -P $MysqlPort -u $DbUser --default-character-set=utf8mb4 -e `
        "CREATE DATABASE IF NOT EXISTS ``$DbName`` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci; SHOW DATABASES LIKE '$DbName';"
    if ($LASTEXITCODE -ne 0) { throw "DB 생성 실패 (비밀번호·MySQL 실행 여부를 확인하세요)" }
} finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}

$secretFile = Join-Path $backendDir "application-local-secret.yml"
if (Test-Path $secretFile) {
    Write-Host "이미 있음 (덮어쓰지 않음): $secretFile"
} else {
    $escaped = $plain.Replace('\', '\\').Replace('"', '\"')
    $url = "jdbc:mysql://${MysqlHost}:${MysqlPort}/${DbName}?serverTimezone=Asia/Seoul&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true"
    @"
# 로컬 전용 비밀 설정 (git 에 올라가지 않음)
spring:
  datasource:
    url: "$url"
    username: "$DbUser"
    password: "$escaped"

# AI 메뉴 추천을 쓰려면 Gemini API 키 입력
# gemini:
#   api:
#     key: "발급받은_키"
"@ | ForEach-Object { [IO.File]::WriteAllText($secretFile, $_, (New-Object Text.UTF8Encoding $false)) }  # BOM 없는 UTF-8
    Write-Host "생성: $secretFile"
}

Write-Host ""
Write-Host "완료. 다음 순서로 실행하세요:"
Write-Host "  cd Backend; mvn spring-boot:run     # 첫 실행 때 테이블 + 메뉴 42개 자동 생성"
Write-Host "  npm install; npm run dev            # 프로젝트 루트, http://localhost:5173"
