# SRS 录制功能配置脚本
# 用于配置 SRS Docker 容器的录制目录挂载

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  SRS Live Recording Setup Script" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# 1. Create recording directory
Write-Host "[1/4] Creating recording directory..." -ForegroundColor Yellow
$recordDir = "D:\MyProject\javaeessob\xihuconference\srs-records\live"
if (!(Test-Path $recordDir)) {
    New-Item -ItemType Directory -Path $recordDir -Force | Out-Null
    Write-Host "  [OK] Recording directory created: $recordDir" -ForegroundColor Green
} else {
    Write-Host "  [OK] Recording directory already exists: $recordDir" -ForegroundColor Green
}
Write-Host ""

# 2. Stop and remove old SRS container
Write-Host "[2/4] Stopping old SRS container..." -ForegroundColor Yellow
$srsContainer = docker ps -a --filter "name=srs" --format "{{.Names}}"
if ($srsContainer -eq "srs") {
    docker stop srs | Out-Null
    docker rm srs | Out-Null
    Write-Host "  [OK] Old container removed" -ForegroundColor Green
} else {
    Write-Host "  [OK] No old container found, skip" -ForegroundColor Green
}
Write-Host ""

# 3. Start new SRS container with recording directory mounted
Write-Host "[3/4] Starting new SRS container (with recording directory)..." -ForegroundColor Yellow
docker run -d `
  --name srs `
  -p 1935:1935 `
  -p 1985:1985 `
  -p 8080:8080 `
  -v D:/MyProject/javaeessob/xihuconference/srs.conf:/usr/local/srs/conf/srs.conf `
  -v D:/MyProject/javaeessob/xihuconference/srs-records:/usr/local/srs/objs/nginx/html/records `
  ossrs/srs:5

if ($LASTEXITCODE -eq 0) {
    Write-Host "  [OK] SRS container started successfully" -ForegroundColor Green
} else {
    Write-Host "  [ERROR] Failed to start SRS container" -ForegroundColor Red
    exit 1
}
Write-Host ""

# 4. Wait for SRS to start
Write-Host "[4/4] Waiting for SRS to start..." -ForegroundColor Yellow
Start-Sleep -Seconds 3

# Check container status
$srsStatus = docker ps --filter "name=srs" --format "{{.Status}}"
if ($srsStatus -like "*Up*") {
    Write-Host "  [OK] SRS container is running" -ForegroundColor Green
} else {
    Write-Host "  [ERROR] SRS container is not running properly" -ForegroundColor Red
    Write-Host ""
    Write-Host "Container logs:" -ForegroundColor Yellow
    docker logs srs --tail 20
    exit 1
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  Setup Complete!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

Write-Host "SRS Service Information:" -ForegroundColor Yellow
Write-Host "  RTMP Push Port: 1935" -ForegroundColor White
Write-Host "  HTTP Play Port: 8080" -ForegroundColor White
Write-Host "  HTTP API Port: 1985" -ForegroundColor White
Write-Host "  Recording Directory: D:\MyProject\javaeessob\xihuconference\srs-records" -ForegroundColor White
Write-Host ""

Write-Host "Testing SRS API:" -ForegroundColor Yellow
try {
    $response = Invoke-RestMethod -Uri "http://localhost:1985/api/v1/versions" -Method Get
    Write-Host "  [OK] SRS API is working, version: $($response.data.major).$($response.data.minor).$($response.data.revision)" -ForegroundColor Green
} catch {
    Write-Host "  [ERROR] SRS API test failed: $_" -ForegroundColor Red
}

Write-Host ""
Write-Host "Next steps:" -ForegroundColor Cyan
Write-Host "  1. Restart Spring Boot application (EnableAsync annotation added)" -ForegroundColor White
Write-Host "  2. Create live stream and get push URL" -ForegroundColor White
Write-Host "  3. Configure OBS with push URL and start streaming" -ForegroundColor White
Write-Host "  4. After ending live, recording will be uploaded to MinIO automatically" -ForegroundColor White
Write-Host ""
