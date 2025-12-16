Write-Host '停止SRS服务器...' -ForegroundColor Yellow
docker-compose -f docker-compose-srs.yml down
Write-Host ' SRS服务器已停止' -ForegroundColor Green
