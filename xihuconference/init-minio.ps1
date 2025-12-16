# MinIO 初始化脚本
# 创建 bucket 并设置公开访问权限

Write-Host "===========================================" -ForegroundColor Cyan
Write-Host "MinIO Bucket 初始化脚本" -ForegroundColor Cyan
Write-Host "===========================================" -ForegroundColor Cyan
Write-Host ""

$BUCKET_NAME = "xihu-conference"
$MINIO_ENDPOINT = "http://localhost:9000"
$MINIO_USER = "minioadmin"
$MINIO_PASSWORD = "minioadmin"

# 检查 Docker 是否运行
Write-Host "[1/4] 检查 Docker 状态..." -ForegroundColor Yellow
$dockerStatus = docker ps --filter "name=xihu-minio" --format "{{.Status}}"
if (-not $dockerStatus) {
    Write-Host "❌ MinIO 容器未运行" -ForegroundColor Red
    Write-Host "请先启动 Docker Desktop 并确保 xihu-minio 容器正在运行" -ForegroundColor Red
    Write-Host ""
    Write-Host "启动命令: docker start xihu-minio" -ForegroundColor Yellow
    pause
    exit 1
}
Write-Host "✓ MinIO 容器正在运行" -ForegroundColor Green
Write-Host ""

# 检查 MinIO Client (mc) 是否安装
Write-Host "[2/4] 检查 MinIO Client..." -ForegroundColor Yellow
$mcPath = Get-Command mc -ErrorAction SilentlyContinue
if (-not $mcPath) {
    Write-Host "MinIO Client (mc) 未安装，正在安装..." -ForegroundColor Yellow
    
    # 下载 mc.exe
    $mcUrl = "https://dl.min.io/client/mc/release/windows-amd64/mc.exe"
    $mcDestination = "$env:USERPROFILE\mc.exe"
    
    try {
        Invoke-WebRequest -Uri $mcUrl -OutFile $mcDestination -UseBasicParsing
        $env:PATH += ";$env:USERPROFILE"
        [Environment]::SetEnvironmentVariable("PATH", $env:PATH, "User")
        Write-Host "✓ MinIO Client 安装成功" -ForegroundColor Green
    } catch {
        Write-Host "❌ 下载失败，请手动安装 MinIO Client" -ForegroundColor Red
        Write-Host "下载地址: $mcUrl" -ForegroundColor Yellow
        pause
        exit 1
    }
} else {
    Write-Host "✓ MinIO Client 已安装" -ForegroundColor Green
}
Write-Host ""

# 配置 mc alias
Write-Host "[3/4] 配置 MinIO 连接..." -ForegroundColor Yellow
mc alias set local $MINIO_ENDPOINT $MINIO_USER $MINIO_PASSWORD --api S3v4 2>$null
if ($LASTEXITCODE -eq 0) {
    Write-Host "✓ MinIO 连接配置成功" -ForegroundColor Green
} else {
    Write-Host "❌ MinIO 连接配置失败" -ForegroundColor Red
    Write-Host "请检查 MinIO 服务是否正常运行" -ForegroundColor Yellow
    pause
    exit 1
}
Write-Host ""

# 创建 bucket
Write-Host "[4/4] 创建 Bucket: $BUCKET_NAME" -ForegroundColor Yellow
$bucketExists = mc ls local/$BUCKET_NAME 2>$null
if ($LASTEXITCODE -eq 0) {
    Write-Host "ℹ Bucket '$BUCKET_NAME' 已存在" -ForegroundColor Cyan
} else {
    mc mb local/$BUCKET_NAME 2>$null
    if ($LASTEXITCODE -eq 0) {
        Write-Host "✓ Bucket '$BUCKET_NAME' 创建成功" -ForegroundColor Green
    } else {
        Write-Host "❌ Bucket 创建失败" -ForegroundColor Red
        pause
        exit 1
    }
}
Write-Host ""

# 设置公开访问权限
Write-Host "设置公开访问权限..." -ForegroundColor Yellow
mc anonymous set download local/$BUCKET_NAME 2>$null
if ($LASTEXITCODE -eq 0) {
    Write-Host "✓ 权限设置成功（公开读取）" -ForegroundColor Green
} else {
    Write-Host "⚠ 权限设置可能失败，但不影响使用" -ForegroundColor Yellow
}
Write-Host ""

Write-Host "===========================================" -ForegroundColor Cyan
Write-Host "✓ MinIO 初始化完成！" -ForegroundColor Green
Write-Host "===========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Bucket 信息：" -ForegroundColor Cyan
Write-Host "  名称: $BUCKET_NAME" -ForegroundColor White
Write-Host "  地址: $MINIO_ENDPOINT/$BUCKET_NAME" -ForegroundColor White
Write-Host "  权限: 公开读取" -ForegroundColor White
Write-Host ""
Write-Host "访问 MinIO 管理控制台: http://localhost:9001" -ForegroundColor Yellow
Write-Host "用户名: $MINIO_USER" -ForegroundColor Yellow
Write-Host "密码: $MINIO_PASSWORD" -ForegroundColor Yellow
Write-Host ""
pause
