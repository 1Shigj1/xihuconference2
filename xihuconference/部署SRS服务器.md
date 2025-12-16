# SRS流媒体服务器部署指南

## 前置要求
- Docker Desktop (Windows/Mac) 或 Docker Engine (Linux)
- 开放端口: 1935, 8080, 1985

## 一键安装脚本

### Windows PowerShell
```powershell
# 1. 创建项目目录
cd d:\MyProject\javaeessob\xihuconference

# 2. 创建必要的目录
New-Item -ItemType Directory -Path srs-hls -Force
New-Item -ItemType Directory -Path srs-hls-backup -Force
New-Item -ItemType Directory -Path srs-records -Force

# 3. 启动SRS服务器
docker run -d --name srs-server `
  --restart unless-stopped `
  -p 1935:1935 `
  -p 8080:8080 `
  -p 1985:1985 `
  -v ${PWD}/srs.conf:/usr/local/srs/conf/srs.conf `
  -v ${PWD}/srs-hls:/usr/local/srs/objs/nginx/html/live `
  -v ${PWD}/srs-records:/usr/local/srs/objs/nginx/html/records `
  ossrs/srs:5

# 4. 检查运行状态
docker ps --filter name=srs-server
docker logs srs-server --tail 20
```

### Linux/Mac
```bash
# 1. 进入项目目录
cd /path/to/javaeessob/xihuconference

# 2. 创建必要的目录
mkdir -p srs-hls srs-hls-backup srs-records

# 3. 启动SRS服务器
docker run -d --name srs-server \
  --restart unless-stopped \
  -p 1935:1935 \
  -p 8080:8080 \
  -p 1985:1985 \
  -v $(pwd)/srs.conf:/usr/local/srs/conf/srs.conf \
  -v $(pwd)/srs-hls:/usr/local/srs/objs/nginx/html/live \
  -v $(pwd)/srs-records:/usr/local/srs/objs/nginx/html/records \
  ossrs/srs:5

# 4. 检查运行状态
docker ps --filter name=srs-server
docker logs srs-server --tail 20
```

## 使用Docker Compose (推荐)

创建 `docker-compose-srs.yml` 文件后执行:

```bash
# 启动
docker-compose -f docker-compose-srs.yml up -d

# 停止
docker-compose -f docker-compose-srs.yml down

# 查看日志
docker-compose -f docker-compose-srs.yml logs -f
```

## 验证安装

### 1. 检查容器状态
```bash
docker ps | grep srs-server
```
应该显示 "Up" 状态

### 2. 测试API
```bash
curl http://localhost:1985/api/v1/versions
```
应该返回SRS版本信息

### 3. 测试推流
```bash
# 使用OBS配置
服务器: rtmp://localhost:1935/live
串流密钥: test
```

### 4. 测试播放
浏览器打开: http://localhost:8080/live/test.m3u8

## 管理命令

```bash
# 启动
docker start srs-server

# 停止
docker stop srs-server

# 重启
docker restart srs-server

# 查看日志
docker logs -f srs-server

# 删除容器
docker rm -f srs-server

# 进入容器
docker exec -it srs-server sh
```

## 端口说明

- **1935**: RTMP推流端口
- **8080**: HTTP-FLV/HLS播放端口
- **1985**: HTTP API管理端口

## 配置文件位置

- 主配置: `./srs.conf`
- HLS输出: `./srs-hls/`
- 录制文件: `./srs-records/`

## 常见问题

### 1. 端口被占用
```bash
# Windows查看端口占用
Get-NetTCPConnection -LocalPort 1935

# 修改端口映射
-p 11935:1935  # 将主机11935映射到容器1935
```

### 2. 配置文件修改后不生效
```bash
# 重启容器
docker restart srs-server
```

### 3. 容器启动失败
```bash
# 查看详细日志
docker logs srs-server

# 检查配置文件语法
docker exec srs-server ./objs/srs -t -c conf/srs.conf
```

## 高级配置

### 1. 修改回调地址

在 `srs.conf` 中找到 `http_hooks` 部分:

```conf
http_hooks {
    enabled         on;
    # Windows/Mac
    on_publish      http://host.docker.internal:8088/api/srs/callback/on_publish;
    # Linux (替换为实际IP)
    # on_publish      http://192.168.1.100:8088/api/srs/callback/on_publish;
}
```

### 2. 修改HLS切片时长

```conf
hls {
    enabled         on;
    hls_fragment    3;  # 每个切片3秒
    hls_window      60; # 保留60秒
}
```

### 3. 启用HTTPS推流

需要SSL证书，参考SRS官方文档配置

## 性能优化

### 1. 限制连接数
```conf
max_connections     1000;
```

### 2. 调整工作线程
```conf
work_dir            ./;
```

## 监控和维护

### 查看实时统计
```bash
curl http://localhost:1985/api/v1/summaries
```

### 查看客户端连接
```bash
curl http://localhost:1985/api/v1/clients
```

### 断开指定客户端
```bash
curl -X DELETE http://localhost:1985/api/v1/clients/{client_id}
```

## 生产环境建议

1. 使用固定IP或域名配置回调地址
2. 配置反向代理(Nginx)处理HTTPS
3. 定期备份HLS切片和录制文件
4. 配置日志轮转
5. 监控磁盘空间使用
6. 设置自动重启策略

## 参考资料

- SRS官方文档: https://ossrs.io/
- Docker Hub: https://hub.docker.com/r/ossrs/srs
- GitHub: https://github.com/ossrs/srs
