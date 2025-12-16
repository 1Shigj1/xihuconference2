# 西湖论剑数字安全大会后端系统

## 快速启动

### 1. 前置要求
- JDK 17或以上
- MySQL 8.0+
- Maven 3.6+ (可选，项目自带Maven Wrapper)

### 2. 数据库初始化
```bash
# 登录MySQL
mysql -u root -p

# 执行建表脚本
source 西湖论剑SQL.sql
```

### 3. 修改配置
编辑 `src/main/resources/application.properties`，根据实际情况修改：
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/XihuConferenceDB_Final_V5
spring.datasource.username=你的数据库用户名
spring.datasource.password=你的数据库密码
```

### 4. 启动项目

#### 方式一：使用Maven Wrapper (推荐)
```bash
# Windows PowerShell
.\mvnw.cmd clean install
.\mvnw.cmd spring-boot:run
```

#### 方式二：使用Maven (需要已安装Maven)
```bash
mvn clean install
mvn spring-boot:run
```

#### 方式三：使用IDE
在IDEA或其他IDE中直接运行 `XihuconferenceApplication` 主类

### 5. 验证启动
访问测试接口：http://localhost:8088/api/test/health

看到以下响应说明启动成功：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "status": "UP",
    "time": "2025-11-25T10:30:00",
    "message": "西湖论剑数字安全大会后端系统运行正常"
  }
}
```

## 主要接口模块

- 大会管理: `/api/conference`
- 用户管理: `/api/user`
- 活动管理: `/api/activity`
- 新闻管理: `/api/news`
- 展商管理: `/api/exhibitor`

详细API文档请查看：`API文档.md`

## 项目特点

✅ 前后端分离架构  
✅ 统一的响应格式  
✅ 完整的CRUD操作  
✅ 分页查询支持  
✅ 跨域配置  
✅ 全局异常处理  
✅ MyBatis-Plus简化开发  
✅ Lombok减少样板代码  

## 技术栈

- **Spring Boot 3.4.12** - 应用框架
- **MyBatis-Plus 3.5.5** - ORM框架
- **MySQL** - 数据库
- **Lombok** - 简化Java代码
- **Hutool** - Java工具库

## 常见问题

### Q1: 端口被占用
修改 `application.properties` 中的 `server.port` 配置

### Q2: 数据库连接失败
检查MySQL是否启动，数据库名称、用户名、密码是否正确

### Q3: 启动后无法访问
检查防火墙设置，确保8088端口未被阻止

## 开发建议

1. 建议使用Postman或Apifox测试API接口
2. 前端开发时注意接口的响应格式
3. 日期时间字段统一使用ISO 8601格式
4. 建议在生产环境关闭SQL日志输出
