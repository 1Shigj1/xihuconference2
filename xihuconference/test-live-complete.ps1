# 直播功能完整测试脚本

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "西湖论剑直播系统 - 完整测试流程" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

$baseUrl = "http://localhost:8088"
$minioUrl = "http://192.168.95.232:9000"

# 测试1: 上传直播封面
Write-Host "【步骤 1】上传直播封面图片..." -ForegroundColor Yellow

# 创建测试图片（如果不存在）
$testImage = "test-cover.jpg"
if (-not (Test-Path $testImage)) {
    Write-Host "请准备一张测试图片并命名为 test-cover.jpg" -ForegroundColor Red
    Write-Host "或者手动调用上传接口测试" -ForegroundColor Red
    $coverUrl = Read-Host "请输入已上传的封面URL（或按Enter跳过）"
} else {
    # 使用 curl 上传
    $uploadResponse = curl.exe -X POST "$baseUrl/api/live/upload-cover" `
        -F "file=@$testImage" `
        -H "Content-Type: multipart/form-data"
    
    Write-Host "上传响应: $uploadResponse" -ForegroundColor Green
    
    # 解析响应获取 URL
    $responseObj = $uploadResponse | ConvertFrom-Json
    $coverUrl = $responseObj.data
    Write-Host "封面URL: $coverUrl" -ForegroundColor Green
}

Write-Host ""

# 测试2: 创建直播流
Write-Host "【步骤 2】创建直播流..." -ForegroundColor Yellow

$createBody = @{
    conferenceId = 1
    title = "PowerShell测试直播"
    coverImg = $coverUrl
} | ConvertTo-Json

$createResponse = Invoke-RestMethod -Uri "$baseUrl/api/live/stream/create" `
    -Method Post `
    -Body $createBody `
    -ContentType "application/json"

$liveId = $createResponse.data.liveId
$rtmpPushUrl = $createResponse.data.rtmpPushUrl
$hlsPlayUrl = $createResponse.data.hlsPlayUrl

Write-Host "直播创建成功！" -ForegroundColor Green
Write-Host "  直播ID: $liveId" -ForegroundColor Cyan
Write-Host "  推流地址: $rtmpPushUrl" -ForegroundColor Cyan
Write-Host "  播放地址: $hlsPlayUrl" -ForegroundColor Cyan

Write-Host ""

# 测试3: 开始直播
Write-Host "【步骤 3】开始直播..." -ForegroundColor Yellow

$startResponse = Invoke-RestMethod -Uri "$baseUrl/api/live/stream/$liveId/start" -Method Post

Write-Host "直播已开始！HLS监控已启动" -ForegroundColor Green
Write-Host ""

Write-Host "【重要】现在请执行以下操作：" -ForegroundColor Yellow
Write-Host "1. 打开 OBS Studio" -ForegroundColor White
Write-Host "2. 设置 → 推流" -ForegroundColor White
Write-Host "   服务器: rtmp://localhost:1935/live" -ForegroundColor White
Write-Host "   串流密钥: $($rtmpPushUrl.Split('?')[1])" -ForegroundColor White
Write-Host "3. 添加视频源（屏幕/摄像头）" -ForegroundColor White
Write-Host "4. 点击【开始推流】" -ForegroundColor White
Write-Host "5. 推流 30 秒以上" -ForegroundColor White
Write-Host ""

$continue = Read-Host "推流完成后，按 Enter 继续测试..."

Write-Host ""

# 测试4: 检查 SRS HLS 文件
Write-Host "【步骤 4】检查 SRS HLS 文件..." -ForegroundColor Yellow

$srsHlsDir = ".\objs\nginx\html\live"
if (Test-Path $srsHlsDir) {
    $hlsFiles = Get-ChildItem $srsHlsDir -Filter "stream_$liveId*"
    Write-Host "找到 $($hlsFiles.Count) 个 HLS 文件：" -ForegroundColor Green
    $hlsFiles | ForEach-Object {
        Write-Host "  - $($_.Name) ($([math]::Round($_.Length/1KB, 2)) KB)" -ForegroundColor Cyan
    }
} else {
    Write-Host "SRS HLS 目录不存在！" -ForegroundColor Red
}

Write-Host ""

# 测试5: 结束直播
Write-Host "【步骤 5】结束直播（将触发上传到MinIO）..." -ForegroundColor Yellow

$stopResponse = Invoke-RestMethod -Uri "$baseUrl/api/live/stream/$liveId/stop" -Method Post

Write-Host "直播已结束！正在上传到MinIO..." -ForegroundColor Green
Write-Host "请等待 15 秒让后台完成上传..." -ForegroundColor Yellow

Start-Sleep -Seconds 15

Write-Host ""

# 测试6: 获取直播详情
Write-Host "【步骤 6】获取直播详情，检查video_url..." -ForegroundColor Yellow

$detailResponse = Invoke-RestMethod -Uri "$baseUrl/api/live/$liveId" -Method Get

$videoUrl = $detailResponse.data.videoUrl
$status = $detailResponse.data.status

Write-Host "直播详情：" -ForegroundColor Green
Write-Host "  状态: $status (2=回放)" -ForegroundColor Cyan
Write-Host "  视频URL: $videoUrl" -ForegroundColor Cyan

if ($videoUrl -like "*9000*" -and $videoUrl -like "*.m3u8") {
    Write-Host "✓ video_url 已更新为 MinIO 地址！" -ForegroundColor Green
} else {
    Write-Host "✗ video_url 未更新或格式不正确" -ForegroundColor Red
}

Write-Host ""

# 测试7: 检查 MinIO 文件
Write-Host "【步骤 7】检查 MinIO 文件..." -ForegroundColor Yellow
Write-Host "MinIO 控制台: http://192.168.95.232:9001" -ForegroundColor Cyan
Write-Host "登录: minioadmin / minioadmin" -ForegroundColor Cyan
Write-Host ""
Write-Host "请在浏览器中打开 MinIO 控制台，检查以下文件：" -ForegroundColor Yellow
Write-Host "  路径: xihu-conference/replays/videos/live_$liveId/" -ForegroundColor Cyan
Write-Host "  应该包含:" -ForegroundColor White
Write-Host "    - stream_$liveId.m3u8" -ForegroundColor White
Write-Host "    - stream_$liveId-0.ts" -ForegroundColor White
Write-Host "    - stream_$liveId-1.ts" -ForegroundColor White
Write-Host "    - ..." -ForegroundColor White

Write-Host ""

# 测试8: 播放回放
Write-Host "【步骤 8】测试回放播放..." -ForegroundColor Yellow
Write-Host "回放地址: $videoUrl" -ForegroundColor Cyan
Write-Host ""
Write-Host "请使用以下方式测试播放：" -ForegroundColor Yellow
Write-Host "1. VLC 播放器: 媒体 → 打开网络串流 → 粘贴URL" -ForegroundColor White
Write-Host "2. 浏览器: 使用 HLS.js 播放器" -ForegroundColor White
Write-Host "3. FFplay: ffplay `"$videoUrl`"" -ForegroundColor White

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "测试完成！" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Cyan

Write-Host ""
Write-Host "测试结果摘要：" -ForegroundColor Yellow
Write-Host "  直播ID: $liveId" -ForegroundColor Cyan
Write-Host "  封面URL: $coverUrl" -ForegroundColor Cyan
Write-Host "  视频URL: $videoUrl" -ForegroundColor Cyan
Write-Host ""

# 最终验证
$finalCheck = Read-Host "是否能正常播放回放？(y/n)"
if ($finalCheck -eq "y") {
    Write-Host "✓ 所有功能正常！" -ForegroundColor Green
} else {
    Write-Host "✗ 请检查日志排查问题" -ForegroundColor Red
    Write-Host "  查看后端日志: 查找关键词 'HLS' 或 'MinIO'" -ForegroundColor Yellow
}
