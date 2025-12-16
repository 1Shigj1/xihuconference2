# =========================================
# 违禁词审核功能一键部署脚本
# =========================================

Write-Host "=========================================" -ForegroundColor Cyan
Write-Host "  违禁词审核功能部署脚本" -ForegroundColor Cyan
Write-Host "=========================================" -ForegroundColor Cyan
Write-Host ""

# 定义颜色输出函数
function Write-Step {
    param([string]$Message)
    Write-Host "[步骤] $Message" -ForegroundColor Green
}

function Write-Info {
    param([string]$Message)
    Write-Host "[信息] $Message" -ForegroundColor Yellow
}

function Write-Success {
    param([string]$Message)
    Write-Host "[成功] $Message" -ForegroundColor Green
}

function Write-Error {
    param([string]$Message)
    Write-Host "[错误] $Message" -ForegroundColor Red
}

# 检查MySQL连接
Write-Step "步骤 1/4: 检查MySQL连接..."
try {
    $mysqlTest = mysql -uroot -p123456 -e "SELECT 1;" 2>&1
    if ($LASTEXITCODE -eq 0) {
        Write-Success "MySQL连接成功"
    } else {
        Write-Error "MySQL连接失败，请检查MySQL服务是否运行"
        Write-Info "提示：请确认用户名为root，密码为123456"
        exit 1
    }
} catch {
    Write-Error "找不到MySQL命令，请确保MySQL已添加到系统PATH"
    exit 1
}

Write-Host ""

# 执行数据库迁移脚本
Write-Step "步骤 2/4: 执行数据库迁移脚本..."
$sqlFile = "数据库迁移_违禁词功能.sql"

if (Test-Path $sqlFile) {
    Write-Info "正在执行SQL脚本: $sqlFile"
    $result = mysql -uroot -p123456 xihuconferencedb < $sqlFile 2>&1
    
    if ($LASTEXITCODE -eq 0) {
        Write-Success "数据库迁移完成"
        
        # 查询违禁词数量
        $count = mysql -uroot -p123456 xihuconferencedb -se "SELECT COUNT(*) FROM banned_words;" 2>&1
        Write-Info "当前违禁词总数: $count"
    } else {
        Write-Error "数据库脚本执行失败"
        Write-Host $result
        exit 1
    }
} else {
    Write-Error "找不到SQL脚本文件: $sqlFile"
    Write-Info "请确保在 javaeessob/xihuconference 目录下运行此脚本"
    exit 1
}

Write-Host ""

# 检查Redis服务
Write-Step "步骤 3/4: 检查Redis服务..."
$redisService = Get-Service -Name "Redis" -ErrorAction SilentlyContinue

if ($redisService) {
    if ($redisService.Status -eq "Running") {
        Write-Success "Redis服务正在运行"
    } else {
        Write-Info "Redis服务未运行，正在启动..."
        try {
            Start-Service -Name "Redis"
            Write-Success "Redis服务启动成功"
        } catch {
            Write-Error "Redis服务启动失败，请以管理员身份运行此脚本"
            exit 1
        }
    }
} else {
    Write-Error "未找到Redis服务"
    Write-Info "请确保Redis已安装并配置为Windows服务"
    exit 1
}

Write-Host ""

# 编译后端项目
Write-Step "步骤 4/4: 编译后端项目..."
Write-Info "正在清理并编译项目（跳过测试）..."

$compileResult = .\mvnw.cmd clean package -DskipTests 2>&1

if ($LASTEXITCODE -eq 0) {
    Write-Success "项目编译成功"
} else {
    Write-Error "项目编译失败"
    Write-Host $compileResult
    exit 1
}

Write-Host ""
Write-Host "=========================================" -ForegroundColor Cyan
Write-Host "  部署完成！" -ForegroundColor Green
Write-Host "=========================================" -ForegroundColor Cyan
Write-Host ""

Write-Info "接下来的操作："
Write-Host "1. 启动后端服务:" -ForegroundColor White
Write-Host "   java -jar target\xihuconference-0.0.1-SNAPSHOT.jar" -ForegroundColor Gray
Write-Host ""
Write-Host "2. 访问Swagger测试:" -ForegroundColor White
Write-Host "   http://localhost:8088/swagger-ui/index.html" -ForegroundColor Gray
Write-Host ""
Write-Host "3. 查看功能说明文档:" -ForegroundColor White
Write-Host "   ..\..\..\帖子违禁词审核功能说明.md" -ForegroundColor Gray
Write-Host ""
Write-Host "4. 查看测试指南:" -ForegroundColor White
Write-Host "   ..\..\..\违禁词审核功能测试指南.md" -ForegroundColor Gray
Write-Host ""

# 询问是否立即启动后端服务
Write-Host "是否立即启动后端服务？(Y/N): " -NoNewline -ForegroundColor Yellow
$response = Read-Host

if ($response -eq "Y" -or $response -eq "y") {
    Write-Info "正在启动后端服务..."
    java -jar target\xihuconference-0.0.1-SNAPSHOT.jar
} else {
    Write-Info "请手动启动后端服务"
}
