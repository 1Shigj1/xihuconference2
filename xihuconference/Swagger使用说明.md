# Swagger API文档集成说明

## 已完成的配置

### 1. Maven依赖
已在 `pom.xml` 中添加了 SpringDoc OpenAPI 依赖：
```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.2.0</version>
</dependency>
```

### 2. Swagger配置类
已创建 `SwaggerConfig.java` 配置文件，包含：
- API基本信息（标题、描述、版本）
- 联系方式
- 服务器配置

### 3. 注释示例
已为以下文件添加了Swagger注释示例：

#### Controller层
- **AuthController**: 认证相关接口
  - `@Tag`: 控制器分组标签
  - `@Operation`: 接口操作描述
  
- **UserController**: 用户管理接口
  - `@Tag`: 控制器分组标签
  - `@Operation`: 接口操作描述
  - `@Parameter`: 参数说明

#### Entity/DTO层
- **User**: 用户实体
- **LoginResponse**: 登录响应
- **WxLoginRequest**: 微信登录请求
- **Result**: 统一响应结果

所有字段都添加了 `@Schema` 注释，包含描述和示例值。

## 访问地址

启动应用后，可以通过以下地址访问：

1. **Swagger UI 界面**  
   http://localhost:8080/swagger-ui.html
   
2. **OpenAPI JSON文档**  
   http://localhost:8080/v3/api-docs

## 常用Swagger注释说明

### Controller层注释

```java
@Tag(name = "模块名称", description = "模块描述")
@RestController
@RequestMapping("/api/xxx")
public class XxxController {
    
    @Operation(summary = "接口简介", description = "接口详细描述")
    @GetMapping("/list")
    public Result<List<Xxx>> list(
        @Parameter(description = "参数说明") @RequestParam String param
    ) {
        // ...
    }
}
```

### 实体类注释

```java
@Schema(description = "实体描述")
@Data
public class User {
    
    @Schema(description = "字段说明", example = "示例值")
    private String name;
    
    @Schema(description = "年龄", example = "25", minimum = "0", maximum = "150")
    private Integer age;
}
```

### 常用注释

| 注解 | 位置 | 说明 |
|------|------|------|
| `@Tag` | Controller类 | 控制器分组标签 |
| `@Operation` | 方法 | 接口操作描述 |
| `@Parameter` | 方法参数 | 参数说明 |
| `@Schema` | 类/字段 | 模型/字段描述 |
| `@ApiResponse` | 方法 | 响应描述 |
| `@Hidden` | 类/方法 | 隐藏接口 |

## 为其他Controller添加注释的步骤

1. **引入注解包**
```java
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
```

2. **在Controller类上添加@Tag**
```java
@Tag(name = "会议管理", description = "会议相关接口")
@RestController
@RequestMapping("/api/conference")
public class ConferenceController {
    // ...
}
```

3. **在方法上添加@Operation**
```java
@Operation(summary = "获取会议列表", description = "分页查询会议信息")
@GetMapping("/list")
public Result<List<Conference>> list() {
    // ...
}
```

4. **在参数上添加@Parameter**
```java
@GetMapping("/page")
public Result<Page<Conference>> page(
    @Parameter(description = "当前页码", example = "1") 
    @RequestParam(defaultValue = "1") Long current,
    
    @Parameter(description = "每页数量", example = "10") 
    @RequestParam(defaultValue = "10") Long size
) {
    // ...
}
```

## 配置建议

### application.properties 可选配置

```properties
# Swagger UI 路径（默认 /swagger-ui.html）
springdoc.swagger-ui.path=/swagger-ui.html

# API文档路径（默认 /v3/api-docs）
springdoc.api-docs.path=/v3/api-docs

# 是否启用Swagger（生产环境建议关闭）
springdoc.api-docs.enabled=true

# 按照Controller类名排序
springdoc.swagger-ui.tags-sorter=alpha

# 按照Method字母顺序排序
springdoc.swagger-ui.operations-sorter=alpha

# 设置要扫描的包
springdoc.packages-to-scan=cn.edu.zjut.xihuconference.controller

# 设置要扫描的路径
springdoc.paths-to-match=/api/**
```

## 后续工作建议

1. **为所有Controller添加注释**
   - ActivityController
   - AgendaController
   - AlipayController
   - CommentController
   - ConferenceController
   - ExhibitorController
   - 等等...

2. **为所有Entity和DTO添加@Schema注释**
   - 实体类字段说明
   - DTO字段说明和示例值

3. **添加统一异常处理的文档说明**

4. **生产环境配置**
   - 考虑在生产环境关闭Swagger
   - 添加访问权限控制

## 示例预览

访问 http://localhost:8080/swagger-ui.html 后，您将看到：
- 左侧：所有Controller分组（通过@Tag定义）
- 中间：每个接口的详细信息
- 右侧：可以直接测试API接口（Try it out）

## 注意事项

1. Swagger UI会自动读取所有 `@RestController` 和 `@Controller` 的接口
2. 即使不添加注释，也会显示基本的接口信息
3. 添加详细注释可以让文档更加清晰易懂
4. 建议在开发过程中持续维护文档注释
