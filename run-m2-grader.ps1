# Run from repo root on branch test/docker-working-2159670 (or main after merging fixes).
# Requires Docker Desktop running (whale icon steady, not "starting").

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

Write-Host "=== Pre-flight ===" -ForegroundColor Cyan
docker info | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Host "Docker is not running. Open Docker Desktop, wait until it is ready, then run this script again." -ForegroundColor Red
    exit 1
}

Write-Host "=== Stop any local compose stack before grader owns Docker ===" -ForegroundColor Cyan
docker compose -f compose.yaml down -v --remove-orphans

Write-Host "=== Maven build (so grader does not hit Maven Central timeouts) ===" -ForegroundColor Cyan
mvn clean package '-DskipTests'
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "=== M2 Grader ===" -ForegroundColor Cyan
docker pull abuelmagd/scalable-grading-system:spring2026-latest
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$previousErrorActionPreference = $ErrorActionPreference
$ErrorActionPreference = "Continue"
try {
docker run --rm `
  -v //var/run/docker.sock:/var/run/docker.sock `
  --tmpfs /grader-ram:exec,size=1024m `
  -v "${PWD}:/repo" `
  -e REPO_PATH=/repo `
  -e PROJECT=M2 `
  -e THEME=FinanceTracker `
  -e DEBUG=1 `
  -e DOCKER_BUILDKIT=0 `
  -e COMPOSE_DOCKER_CLI_BUILD=0 `
  -e M2_DB_WAIT_SECONDS=600 `
  -e M2_MVN_TIMEOUT_SECONDS=2400 `
  abuelmagd/scalable-grading-system:spring2026-latest `
  2>&1 | Tee-Object -FilePath grader-m2-debug.log
} finally {
  $ErrorActionPreference = $previousErrorActionPreference
}

Write-Host "`nLog saved to grader-m2-debug.log" -ForegroundColor Green
Write-Host "If passed, commit signatures: git add .grader-cache/ && git commit -m 'chore: add grader session signature'" -ForegroundColor Yellow
