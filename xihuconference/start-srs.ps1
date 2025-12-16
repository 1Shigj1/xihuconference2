Write-Host '启动SRS服务器...' -ForegroundColor Cyan
docker-compose -f docker-compose-srs.yml up -d
if ($LASTEXITCODE -eq 0) {
    Write-Host ' SRS服务器启动成功!' -ForegroundColor Green
    Write-Host 'RTMP: rtmp://localhost:1935/live/' -ForegroundColor White
    Write-Host 'HTTP: http://localhost:8080/' -ForegroundColor White
    Write-Host 'API: http://localhost:1985/' -ForegroundColor White
    docker ps --filter name=srs-server
}
