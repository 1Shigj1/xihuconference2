# ========================================
# 检查 HLS 路径配置脚本
# ========================================

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "检查 SRS HLS 路径配置" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# 当前工作目录
$currentDir = Get-Location
Write-Host "当前工作目录: $currentDir" -ForegroundColor Yellow
Write-Host ""

# 检查 SRS HLS 输出目录
$hlsDir = Join-Path $currentDir "objs\nginx\html\live"
Write-Host "检查 HLS 目录: $hlsDir" -ForegroundColor Yellow

if (Test-Path $hlsDir) {
    Write-Host "✓ HLS 目录存在" -ForegroundColor Green
    
    # 列出目录内容
    $files = Get-ChildItem $hlsDir -File
    Write-Host "`n目录内容 ($($files.Count) 个文件):" -ForegroundColor Yellow
    
    foreach ($file in $files | Select-Object -First 10) {
        Write-Host "  - $($file.Name) ($([math]::Round($file.Length/1KB, 2)) KB)" -ForegroundColor Gray
    }
    
    if ($files.Count -gt 10) {
        Write-Host "  ... 还有 $($files.Count - 10) 个文件" -ForegroundColor Gray
    }
    
    # 统计文件类型
    $m3u8Files = $files | Where-Object { $_.Extension -eq ".m3u8" }
    $tsFiles = $files | Where-Object { $_.Extension -eq ".ts" }
    
    Write-Host "`n文件统计:" -ForegroundColor Yellow
    Write-Host "  .m3u8 文件: $($m3u8Files.Count)" -ForegroundColor Cyan
    Write-Host "  .ts 文件: $($tsFiles.Count)" -ForegroundColor Cyan
    
} else {
    Write-Host "✗ HLS 目录不存在!" -ForegroundColor Red
    Write-Host "`n可能的原因:" -ForegroundColor Yellow
    Write-Host "  1. SRS 容器未启动" -ForegroundColor Gray
    Write-Host "  2. Docker 卷挂载路径不正确" -ForegroundColor Gray
    Write-Host "  3. SRS 配置中 HLS 输出路径不正确" -ForegroundColor Gray
    
    Write-Host "`n建议操作:" -ForegroundColor Yellow
    Write-Host "  1. 检查 SRS 容器状态: docker ps" -ForegroundColor Cyan
    Write-Host "  2. 检查 Docker 挂载: docker inspect <container-id>" -ForegroundColor Cyan
    Write-Host "  3. 进入容器检查: docker exec -it <container-id> ls -la /usr/local/srs/objs/nginx/html/live/" -ForegroundColor Cyan
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan

# 检查录制目录
$recordDir = Join-Path $currentDir "srs-records\live"
Write-Host "`n检查录制目录: $recordDir" -ForegroundColor Yellow

if (Test-Path $recordDir) {
    Write-Host "✓ 录制目录存在" -ForegroundColor Green
    
    $recordFiles = Get-ChildItem $recordDir -File
    Write-Host "`n录制文件 ($($recordFiles.Count) 个):" -ForegroundColor Yellow
    
    foreach ($file in $recordFiles | Select-Object -First 5) {
        Write-Host "  - $($file.Name) ($([math]::Round($file.Length/1MB, 2)) MB)" -ForegroundColor Gray
    }
    
} else {
    Write-Host "✗ 录制目录不存在" -ForegroundColor Red
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "路径建议" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "如果 HLS 目录不存在,请按以下步骤修改:" -ForegroundColor Yellow
Write-Host ""
Write-Host "方法1: 修改代码中的路径 (推荐)" -ForegroundColor Cyan
Write-Host "  在 HLSUploadService.java 中修改:" -ForegroundColor Gray
Write-Host "  String hlsDir = `"D:/MyProject/javaeessob/xihuconference/srs-hls`";" -ForegroundColor Gray
Write-Host ""
Write-Host "方法2: 创建符号链接" -ForegroundColor Cyan
Write-Host "  在当前目录下创建 objs 目录并配置 SRS 输出到此处" -ForegroundColor Gray
Write-Host ""
Write-Host "方法3: 配置 SRS Docker 挂载 (最佳方案)" -ForegroundColor Cyan
Write-Host "  docker run -d --name srs \\" -ForegroundColor Gray
Write-Host "    -v `"$($currentDir)\srs-hls:/usr/local/srs/objs/nginx/html/live`" \\" -ForegroundColor Gray
Write-Host "    -v `"$($currentDir)\srs-records:/var/srs-records`" \\" -ForegroundColor Gray
Write-Host "    ossrs/srs:5.0.213" -ForegroundColor Gray
Write-Host ""
