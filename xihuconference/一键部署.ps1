# 西湖论剑直播系统 - 一键部署SRS服务器
# 适用于任何Windows电脑

param(
    [string]$BackendIP = "host.docker.internal",
    [int]$BackendPort = 8088
)

Write-Host "=====================================" -ForegroundColor Cyan
Write-Host "  SRS流媒体服务器一键部署脚本" -ForegroundColor Cyan
Write-Host "=====================================" -ForegroundColor Cyan
Write-Host ""

# 1. 检查Docker
Write-Host "[1/6] 检查Docker..." -ForegroundColor Yellow
try {
    $dockerVersion = docker --version
    Write-Host "  Docker版本: $dockerVersion" -ForegroundColor Green
} catch {
    Write-Host "  错误: Docker未安装!" -ForegroundColor Red
    Write-Host "  请从 https://www.docker.com/products/docker-desktop 下载安装" -ForegroundColor Yellow
    exit 1
}

# 2. 创建目录
Write-Host ""
Write-Host "[2/6] 创建必要目录..." -ForegroundColor Yellow
$dirs = @("srs-hls", "srs-hls-backup", "srs-records")
foreach ($dir in $dirs) {
    if (-not (Test-Path $dir)) {
        New-Item -ItemType Directory -Path $dir -Force | Out-Null
        Write-Host "  创建: $dir" -ForegroundColor Green
    } else {
        Write-Host "  存在: $dir" -ForegroundColor Gray
    }
}

# 3. 检查配置文件
Write-Host ""
Write-Host "[3/6] 检查配置文件..." -ForegroundColor Yellow
if (-not (Test-Path "srs.conf")) {
    Write-Host "  错误: srs.conf不存在!" -ForegroundColor Red
    Write-Host "  请确保在项目xihuconference目录下运行此脚本" -ForegroundColor Yellow
    exit 1
}
Write-Host "  srs.conf: 已找到" -ForegroundColor Green

# 4. 更新回调地址
Write-Host ""
Write-Host "[4/6] 配置回调地址..." -ForegroundColor Yellow
Write-Host "  后端地址: ${BackendIP}:${BackendPort}" -ForegroundColor White

# 5. 停止旧容器
Write-Host ""
Write-Host "[5/6] 清理旧容器..." -ForegroundColor Yellow
$existing = docker ps -a --filter name=srs-server --format "{{.Names}}" 2>$null
if ($existing) {
    Write-Host "  停止并删除旧容器..." -ForegroundColor Gray
    docker stop srs-server 2>$null | Out-Null
    docker rm srs-server 2>$null | Out-Null
    Write-Host "  旧容器已清理" -ForegroundColor Green
} else {
    Write-Host "  无旧容器需要清理" -ForegroundColor Gray
}

# 6. 启动SRS
Write-Host ""
Write-Host "[6/6] 启动SRS服务器..." -ForegroundColor Yellow
$currentPath = (Get-Location).Path.Replace("\", "/")

docker run -d --name srs-server `
    --restart unless-stopped `
    -p 1935:1935 `
    -p 8080:8080 `
    -p 1985:1985 `
    -v "${currentPath}/srs.conf:/usr/local/srs/conf/srs.conf" `
    -v "${currentPath}/srs-hls:/usr/local/srs/objs/nginx/html/live" `
    -v "${currentPath}/srs-records:/usr/local/srs/objs/nginx/html/records" `
    ossrs/srs:5

if ($LASTEXITCODE -eq 0) {
    Write-Host ""
    Write-Host "=====================================" -ForegroundColor Green
    Write-Host "  SRS服务器部署成功!" -ForegroundColor Green
    Write-Host "=====================================" -ForegroundColor Green
    Write-Host ""
    
    # 等待启动
    Write-Host "等待服务启动..." -ForegroundColor Gray
    Start-Sleep -Seconds 3
    
    # 检查状态
    $status = docker ps --filter name=srs-server --format "{{.Status}}"
    if ($status) {
        Write-Host "容器状态: $status" -ForegroundColor Green
    }
    
    Write-Host ""
    Write-Host "服务信息:" -ForegroundColor Cyan
    Write-Host "  RTMP推流: rtmp://localhost:1935/live" -ForegroundColor White
    Write-Host "  HLS播放:  http://localhost:8080/live/{stream}.m3u8" -ForegroundColor White
    Write-Host "  HTTP API: http://localhost:1985/api/v1/" -ForegroundColor White
    Write-Host ""
    Write-Host "管理命令:" -ForegroundColor Cyan
    Write-Host "  查看日志: docker logs -f srs-server" -ForegroundColor White
    Write-Host "  停止服务: docker stop srs-server" -ForegroundColor White
    Write-Host "  启动服务: docker start srs-server" -ForegroundColor White
    Write-Host "  重启服务: docker restart srs-server" -ForegroundColor White
    Write-Host ""
    Write-Host "下一步:" -ForegroundColor Yellow
    Write-Host "  1. 启动Spring Boot后端(端口$BackendPort)" -ForegroundColor White
    Write-Host "  2. 使用后端API创建直播流" -ForegroundColor White
    Write-Host "  3. 在OBS中配置推流" -ForegroundColor White
    Write-Host ""
    
} else {
    Write-Host ""
    Write-Host "=====================================" -ForegroundColor Red
    Write-Host "  部署失败!" -ForegroundColor Red
    Write-Host "=====================================" -ForegroundColor Red
    Write-Host ""
    Write-Host "可能的原因:" -ForegroundColor Yellow
    Write-Host "  1. 端口被占用(1935/8080/1985)" -ForegroundColor White
    Write-Host "  2. Docker服务未运行" -ForegroundColor White
    Write-Host "  3. srs.conf配置有误" -ForegroundColor White
    Write-Host ""
    Write-Host "查看详细日志:" -ForegroundColor Yellow
    Write-Host "  docker logs srs-server" -ForegroundColor White
    exit 1
}

Write-Host ""
