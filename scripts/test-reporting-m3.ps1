<#
.SYNOPSIS
Tests the Finance Tracker M3 Reporting Service and its integration.

.DESCRIPTION
This script verifies the docker-compose configuration, builds the reporting service container, 
runs unit/integration tests using Maven, and checks the health endpoint.
#>

Write-Host "========================================="
Write-Host "  Finance Tracker M3 Reporting Service   "
Write-Host "  Integration Test & Verification Script "
Write-Host "========================================="
Write-Host ""

# 1. Validate docker-compose syntax
Write-Host "[1/4] Validating docker-compose configuration..."
docker compose -f docker-compose.yaml config
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: docker-compose.yaml configuration is invalid." -ForegroundColor Red
    exit 1
}
Write-Host "-> Configuration is valid." -ForegroundColor Green
Write-Host ""

# 2. Run reporting service Maven tests
Write-Host "[2/4] Running Maven tests for reporting-service..."
mvn -f reporting-service/pom.xml test
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Maven tests failed." -ForegroundColor Red
    exit 1
}
Write-Host "-> Maven tests passed." -ForegroundColor Green
Write-Host ""

# 3. Build and Start the containers (Detached mode)
Write-Host "[3/4] Building and starting Docker containers..."
docker compose -f docker-compose.yaml up --build -d
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: Failed to build/start docker containers." -ForegroundColor Red
    exit 1
}
Write-Host "-> Containers started successfully." -ForegroundColor Green
Write-Host ""

# 4. Wait for services to be ready and check health
Write-Host "[4/4] Checking Reporting Service Health Endpoint..."
Write-Host "Waiting for the service to start (approx 30-45s)..."
Start-Sleep -Seconds 30

$retryCount = 0
$maxRetries = 5
$isHealthy = $false

while ($retryCount -lt $maxRetries) {
    try {
        $response = Invoke-WebRequest -Uri "http://localhost:8084/api/reports/events/health" -UseBasicParsing -ErrorAction Stop
        if ($response.StatusCode -eq 200) {
            Write-Host "-> Reporting Service is HEALTHY!" -ForegroundColor Green
            Write-Host "Response: " $response.Content
            $isHealthy = $true
            break
        }
    } catch {
        Write-Host "Attempt $($retryCount + 1)/$maxRetries: Service not ready yet... Waiting 10 seconds." -ForegroundColor Yellow
        Start-Sleep -Seconds 10
        $retryCount++
    }
}

if (-not $isHealthy) {
    Write-Host "ERROR: Reporting Service failed health check after maximum retries." -ForegroundColor Red
    Write-Host "Fetching logs for debugging:"
    docker compose logs reporting-service --tail=50
    exit 1
}

Write-Host ""
Write-Host "========================================="
Write-Host "  All Reporting Service checks passed!   "
Write-Host "========================================="
exit 0
