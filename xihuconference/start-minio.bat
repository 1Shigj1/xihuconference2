@echo off
REM MinIO 启动脚本
REM 数据目录: D:\MinIO\data
REM 配置目录: D:\MinIO\config
REM 控制台端口: 9001
REM API端口: 9000

echo 正在启动 MinIO 服务器...
echo 控制台地址: http://localhost:9001
echo API地址: http://localhost:9000
echo 用户名: minioadmin
echo 密码: minioadmin
echo.

REM 创建数据目录
if not exist "D:\MinIO\data" mkdir "D:\MinIO\data"
if not exist "D:\MinIO\config" mkdir "D:\MinIO\config"

REM 启动 MinIO
cd /d D:\MinIO
minio.exe server D:\MinIO\data --console-address ":9001" --address ":9000"

pause
