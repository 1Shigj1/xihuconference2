# 西湖论剑数字安全大会 - API 接口文档

**版本**: v1.5 🆕  
**更新时间**: 2025-12-08  
**服务器地址**: http://localhost:8088  
**数据库**: xihuconferencedb  
**流媒体服务**: SRS 5.0.213 (localhost:1935/8080)  
**对象存储**: MinIO (localhost:9000)

---

## 📋 目录

1. [快速开始](#快速开始)
2. [全局说明](#全局说明)
3. [数据表与实体映射](#数据表与实体映射)
4. [API 接口清单](#api-接口清单)
5. [响应格式规范](#响应格式规范)
6. [字段映射详解](#字段映射详解)
7. [MinIO对象存储说明](#minio对象存储说明)

---

## 快速开始

### 1. 服务地址
- **后端API**: http://localhost:8088
- **MinIO API**: http://localhost:9000
- **MinIO控制台**: http://localhost:9001
- **数据库**: xihuconferencedb (MySQL 8.0+)

### 2. 启动服务

**启动MinIO**:
```powershell
cd D:\MinIO
.\start-minio.bat
```

**启动后端**:
```powershell
cd d:\MyProject\javaeessob\xihuconference
cmd /c "mvnw.cmd spring-boot:run"
```

### 3. 测试接口

**健康检查**:
```bash
curl http://localhost:8088/api/test/health
```

**获取大会列表**:
```bash
curl http://localhost:8088/api/conference/list
```

**上传图片**:
```bash
curl -X POST http://localhost:8088/api/upload/image -F "file=@test.jpg"
```

**创建直播** 🆕:
```bash
# 1. 上传直播封面
curl -X POST http://localhost:8088/api/live/upload-cover -F "file=@cover.jpg"

# 2. 创建直播流
curl -X POST http://localhost:8088/api/live/stream/create \
  -H "Content-Type: application/json" \
  -d '{"conferenceId":1,"title":"开幕式直播","coverImg":"..."}'

# 3. 开始直播
curl -X POST http://localhost:8088/api/live/stream/8/start

# 4. 结束直播
curl -X POST http://localhost:8088/api/live/stream/8/stop
```

### 4. 常用接口速查

| 功能 | 接口 | 方法 |
|------|------|------|
| 获取大会列表 | /api/conference/list | GET |
| 获取议程列表 | /api/agenda/list?conferenceId=1 | GET |
| 获取新闻列表 | /api/news/list?conferenceId=1 | GET |
| 获取嘉宾列表 | /api/guests/list | GET |
| 获取活动列表 | /api/activity/list?conferenceId=1 | GET |
| 报名参加活动 | /api/activity/join | POST |
| 活动渠道统计 | /api/activity/{id}/channel-statistics | GET |
| 活动综合统计 | /api/activity/{id}/statistics | GET |
| **记录活动浏览** 🆕 | /api/activity/view | POST |
| **收藏活动** 🆕 | /api/activity/favorite | POST |
| 获取展商列表 | /api/exhibitor/list?conferenceId=1 | GET |
| **上传直播封面** 🆕 | /api/live/upload-cover | POST |
| **创建直播流** 🆕 | /api/live/stream/create | POST |
| **开始直播** 🆕 | /api/live/stream/{id}/start | POST |
| **结束直播** 🆕 | /api/live/stream/{id}/stop | POST |
| **获取直播列表** 🆕 | /api/live/streams | GET |
| **获取直播详情** 🆕 | /api/live/{id} | GET |
| **点赞直播** 🆕 | /api/live/{id}/like | POST |
| 每日签到 | /api/points/checkin?userId=1 | POST |
| 查询积分余额 | /api/points/balance/{userId} | GET |
| 执行抽奖 | /api/lottery/draw?userId=1&conferenceId=1 | POST |
| 获取奖品列表 | /api/lottery/prizes?conferenceId=1 | GET |
| 拍照打卡 | /api/checkin/photo | POST |
| 直播转发打卡 | /api/checkin/live-share | POST |
| 今日打卡状态 | /api/checkin/status?userId=1 | GET |
| 取消订单 | /api/order/cancel/{orderNo} | POST |
| 订单退款 | /api/alipay/refund | POST |
| 上传图片 | /api/upload/image | POST |
| 上传视频 | /api/upload/video | POST |
| 上传文件 | /api/upload/file | POST |

### 5. 新增字段速查

| 表名 | 新增字段 | 用途 |
|------|---------|------|
| sys_conferences | posterUrl | 大会海报URL |
| sys_conferences | promoVideoUrl | 大会宣传视频URL |
| materials | coverImg | 资料封面图URL |
| users | password | 用户密码（管理员用） |
| users | status | 用户状态（0=禁用,1=正常,2=冻结） |

### 6. 积分抽奖快速测试

**测试流程**:
```powershell
# 1. 每日签到获得积分 (+10积分)
Invoke-RestMethod -Uri "http://localhost:8088/api/points/checkin?userId=1" -Method POST

# 2. 查询当前积分余额
Invoke-RestMethod -Uri "http://localhost:8088/api/points/balance/1" -Method GET

# 3. 查看可抽取的奖品列表
Invoke-RestMethod -Uri "http://localhost:8088/api/lottery/prizes?conferenceId=1" -Method GET

# 4. 执行抽奖 (-100积分)
Invoke-RestMethod -Uri "http://localhost:8088/api/lottery/draw?userId=1&conferenceId=1" -Method POST

# 5. 查看抽奖记录
Invoke-RestMethod -Uri "http://localhost:8088/api/lottery/records?userId=1" -Method GET

# 6. 查看积分流水
Invoke-RestMethod -Uri "http://localhost:8088/api/points/logs?userId=1" -Method GET

# 7. 查看抽奖统计
Invoke-RestMethod -Uri "http://localhost:8088/api/lottery/stats/1" -Method GET
```

**注意事项**:
- 每日签到每天只能签到一次
- 每次抽奖消耗100积分
- 分享活动可获得5积分
- 中奖概率由数据库中的 `probability` 字段决定
- 奖品库存为0时不参与抽奖

---

## 全局说明

### 1. 响应格式

所有接口统一返回格式:

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {}
}
```

### 2. 状态码

| 状态码 | 说明 |
|--------|------|
| 200 | 成功 |
| 400 | 请求参数错误 |
| 500 | 服务器内部错误 |

### 3. 分页格式

```json
{
  "code": 200,
  "data": {
    "records": [],
    "total": 100,
    "size": 10,
    "current": 1,
    "pages": 10
  }
}
```

### 4. 跨域支持

所有接口已开启 CORS，前端可直接调用。

---

## 数据表与实体映射

| 序号 | 数据库表名 | Java 实体类 | 说明 |
|------|-----------|-------------|------|
| 1 | sys_conferences | Conference | 大会届次主表 |
| 2 | venues | Venue | 场馆表 |
| 3 | users | User | 用户表 |
| 4 | news_articles | NewsArticle | 新闻资讯表 |
| 5 | materials | Material | 资料/文件表 |
| 6 | conference_agendas | ConferenceAgenda | 大会议程表 |
| 7 | live_replays | LiveReplay | 直播回放表 |
| 8 | agenda_items | AgendaItem | 详细日程表 |
| 9 | guests | Guest | 嘉宾库 |
| 10 | agenda_item_guests | AgendaItemGuest | 日程嘉宾关联表 |
| 11 | activities | Activity | 精彩活动表 |
| 12 | orders | Order | 订单表 |
| 13 | activity_participations | ActivityParticipation | 活动参与记录表 |
| 14 | topics | Topic | 话题表 |
| 15 | posts | Post | 动态/帖子表 |
| 16 | interaction_logs | InteractionLog | 互动日志表 |
| 17 | comments | Comment | 评论表 |
| 18 | exhibitors | Exhibitor | 展商表 |
| 19 | products | Product | 产品表 |
| 20 | product_trials | ProductTrial | 产品试用申请表 |
| 21 | point_logs | PointLog | 积分流水表 |
| 22 | prizes | Prize | 奖品表 |
| 23 | lottery_records | LotteryRecord | 抽奖记录表 |
| 24 | conference_guides | ConferenceGuide | 参会指南表 |
| 25 | highlight_gallery | HighlightGallery | 精彩瞬间表 |
| 26 | user_agenda_subscriptions | UserAgendaSubscription | 用户议程订阅表 |
| 27 | live_replays | LiveReplay | 直播回放表 🆕 |

---

## API 接口清单

### 1️⃣ 系统模块

#### 1.1 欢迎页
```http
GET /
```

#### 1.2 API 索引
```http
GET /api
```

#### 1.3 健康检查
```http
GET /api/test/health
GET /api/test/hello
```

---

### 2️⃣ 大会管理 (/api/conference)

#### 2.1 分页查询大会列表
```http
GET /api/conference/page?current=1&size=10&year=2025
```

**响应示例**:
```json
{
  "code": 200,
  "data": {
    "records": [
      {
        "id": 1,
        "year": 2025,
        "name": "2025西湖论剑·数字安全大会",
        "theme": "数智安全 创新未来",
        "posterUrl": "http://localhost:9000/xihu-conference/images/poster-2025.png",
        "promoVideoUrl": "http://localhost:9000/xihu-conference/videos/promo-2025.mp4",
        "domainKey": "2025",
        "startDate": "2025-04-15",
        "endDate": "2025-04-17",
        "status": 1,
        "createTime": "2025-01-01 10:00:00"
      }
    ],
    "total": 1
  }
}
```

#### 2.2 获取所有大会列表
```http
GET /api/conference/list
```

#### 2.3 根据 ID 查询大会
```http
GET /api/conference/{id}
```

#### 2.4 创建大会
```http
POST /api/conference
Content-Type: application/json

{
  "year": 2025,
  "name": "2025西湖论剑·数字安全大会",
  "theme": "数智安全 创新未来",
  "posterUrl": "http://localhost:9000/xihu-conference/images/poster-2025.png",
  "promoVideoUrl": "http://localhost:9000/xihu-conference/videos/promo-2025.mp4",
  "startDate": "2025-04-15",
  "endDate": "2025-04-17"
}
```

#### 2.5 更新大会
```http
PUT /api/conference
```

#### 2.6 删除大会
```http
DELETE /api/conference/{id}
```

---

### 3️⃣ 场馆管理 (/api/venue)

#### 3.1 获取场馆列表
```http
GET /api/venue/list?conferenceId=1
```

**响应示例**:
```json
{
  "code": 200,
  "data": [
    {
      "id": 1,
      "conferenceId": 1,
      "name": "中国数谷大厦",
      "address": "杭州市西湖区云栖小镇",
      "mapImageUrl": "https://example.com/map.jpg",
      "description": "主会场，可容纳500人",
      "createTime": "2025-01-01 10:00:00"
    }
  ]
}
```

#### 3.2 根据 ID 查询场馆
```http
GET /api/venue/{id}
```

---

### 4️⃣ 用户管理 (/api/user)

#### 4.1 分页查询用户
```http
GET /api/user/page?current=1&size=10
```

#### 4.2 获取用户列表
```http
GET /api/user/list
```

#### 4.3 根据 ID 查询用户
```http
GET /api/user/{id}
```

#### 4.4 根据 OpenID 查询用户
```http
GET /api/user/openid/{openid}
```

**响应示例**:
```json
{
  "code": 200,
  "data": {
    "id": 1,
    "openid": "ox1234567890",
    "password": null,
    "nickname": "张三",
    "avatarUrl": "https://example.com/avatar.jpg",
    "phone": "13800138000",
    "realName": "张三",
    "company": "阿里巴巴",
    "department": "安全部",
    "position": "安全专家",
    "email": "zhangsan@example.com",
    "faceImgUrl": null,
    "roleType": 1,
    "pointsBalance": 100,
    "status": 1,
    "createTime": "2025-01-01 10:00:00"
  }
}
```

**字段说明**:
- `password`: 密码字段(加密存储,小程序用户为null,管理员账户有密码)
- `status`: 用户状态 (0=禁用, 1=正常, 2=冻结)

#### 4.5 创建用户
```http
POST /api/user
```

#### 4.6 更新用户信息
```http
PUT /api/user
```

#### 4.7 删除用户
```http
DELETE /api/user/{id}
```

#### 4.8 禁用/启用用户
```http
PUT /api/user/status
Content-Type: application/json

{
  "userId": 1,
  "status": 0
}
```

**请求参数**:
- `status`: 状态值 (0=禁用, 1=正常, 2=冻结)

**响应示例**:
```json
{
  "code": 200,
  "message": "用户状态已更新"
}
```

**说明**: 管理员接口,用于封禁或解封用户

#### 4.9 重置用户密码
```http
PUT /api/user/reset-password
Content-Type: application/json

{
  "userId": 1,
  "newPassword": "123456"
}
```

**说明**: 管理员接口,为用户重置密码

#### 4.10 每日签到
```http
POST /api/user/signin
Content-Type: application/json

{
  "userId": 1,
  "conferenceId": 1
}
```

#### 4.11 抽奖
```http
POST /api/user/lottery
Content-Type: application/json

{
  "userId": 1,
  "conferenceId": 1
}
```

#### 4.12 我的订单
```http
GET /api/user/my-orders?userId=1
```

#### 4.13 我的议程
```http
GET /api/user/my-agendas?userId=1
```

#### 4.14 我的奖品
```http
GET /api/user/my-prizes?userId=1
```

#### 4.15 积分流水
```http
GET /api/user/point-logs?userId=1
```

---

### 5️⃣ 新闻资讯 (/api/news)

#### 5.1 分页查询新闻
```http
GET /api/news/page?current=1&size=10&conferenceId=1
```

**响应示例**:
```json
{
  "code": 200,
  "data": {
    "records": [
      {
        "id": 1,
        "conferenceId": 1,
        "title": "2025西湖论剑即将开幕",
        "coverImg": "https://example.com/news.jpg",
        "publisher": "大会组委会",
        "content": "<p>新闻正文...</p>",
        "publishDate": "2025-04-01",
        "viewCount": 1580,
        "createTime": "2025-04-01 10:00:00"
      }
    ],
    "total": 10
  }
}
```

#### 5.2 获取新闻列表
```http
GET /api/news/list?conferenceId=1
```

#### 5.3 查看新闻详情（自动增加浏览量）
```http
GET /api/news/{id}
```

#### 5.4 创建新闻
```http
POST /api/news
```

#### 5.5 更新新闻
```http
PUT /api/news
```

#### 5.6 删除新闻
```http
DELETE /api/news/{id}
```

---

### 6️⃣ 议程管理 (/api/agenda)

#### 6.1 获取议程列表
```http
GET /api/agenda/list?conferenceId=1
```

**响应示例**:
```json
{
  "code": 200,
  "data": [
    {
      "id": 1,
      "conferenceId": 1,
      "venueId": 1,
      "title": "主论坛",
      "tags": "人工智能,网络安全",
      "location": "主会场A厅",
      "agendaDate": "2025-04-15",
      "startTime": "09:00:00",
      "endTime": "12:00:00",
      "createTime": "2025-04-01 10:00:00"
    }
  ]
}
```

**说明**: 
- `title`: 议程标题(如"主论坛")
- `tags`: 标签,逗号分隔
- `location`: 具体位置(如"主会场A厅")
- 基础列表不包含 items 和 guests,需要调用详情接口获取

#### 6.2 查看议程详情（含日程项和嘉宾）
```http
GET /api/agenda/{id}?userId=1
```

**响应示例**:
```json
{
  "code": 200,
  "data": {
    "id": 1,
    "conferenceId": 1,
    "venueId": 1,
    "title": "主论坛",
    "tags": "人工智能,网络安全",
    "location": "主会场A厅",
    "agendaDate": "2025-04-15",
    "startTime": "09:00:00",
    "endTime": "12:00:00",
    "createTime": "2025-04-01 10:00:00",
    "isSubscribed": true,
    "items": [
      {
        "id": 1,
        "agendaId": 1,
        "subject": "开幕致辞",
        "startTime": "09:00:00",
        "endTime": "09:30:00",
        "sortOrder": 1,
        "guests": [
          {
            "id": 1,
            "name": "李明",
            "avatarUrl": "https://example.com/guest1.jpg",
            "intro": "网络安全专家,从事安全研究20年"
          }
        ]
      },
      {
        "id": 2,
        "agendaId": 1,
        "subject": "主题演讲:AI安全新趋势",
        "startTime": "09:30:00",
        "endTime": "10:30:00",
        "sortOrder": 2,
        "guests": [
          {
            "id": 2,
            "name": "王芳",
            "avatarUrl": "https://example.com/guest2.jpg",
            "intro": "AI安全专家"
          }
        ]
      }
    ]
  }
}
```

**字段说明**:
- `subject`: 日程项主题(不是title)
- `sortOrder`: 排序序号
- `guests`: 嘉宾数组,只有 `name`, `avatarUrl`, `intro` 三个字段
- `isSubscribed`: 当前用户是否已订阅(需要传userId参数)

#### 6.3 订阅/取消订阅议程
```http
POST /api/agenda/subscribe
Content-Type: application/json

{
  "userId": 1,
  "agendaId": 1,
  "action": "subscribe"
}
```

**请求参数**:
- `action`: 操作类型 (`subscribe`=订阅, `unsubscribe`=取消订阅)userId": 1,
  "agendaId": 1
}
```

---

### 7️⃣ 嘉宾管理 (/api/guests)

#### 7.1 搜索嘉宾列表
```http
GET /api/guests/list?search=关键词
```

**响应示例**:
```json
{
  "code": 200,
  "data": [
    {
      "id": 1,
      "name": "李明",
      "avatarUrl": "https://example.com/guest1.jpg",
      "intro": "网络安全专家，从事安全研究20年"
    }
  ]
}
```

**字段说明**:
- ⚠️ 嘉宾表只有 3 个字段: `name`, `avatarUrl`, `intro`
- ❌ 不包含: `title`(职位), `company`(公司), `bio`(简介已改为intro)
- `search` 参数会同时搜索姓名和简介

#### 7.2 查看嘉宾详情
```http
GET /api/guests/{id}
```

**响应示例**:
```json
{
  "code": 200,
  "data": {
    "id": 1,
    "name": "李明",
    "avatarUrl": "https://example.com/guest1.jpg",
    "intro": "网络安全专家，从事安全研究20年"
  }
}
```

---

### 8️⃣ 活动管理 (/api/activity)

#### 8.1 分页查询活动
```http
GET /api/activity/page?current=1&size=10&category=EXPO
```

**参数说明**:
- `category`: 活动分类 (EXPO=展览, FORUM=论坛, WORKSHOP=工作坊)

#### 8.2 获取活动列表
```http
GET /api/activity/list?conferenceId=1&category=EXPO
```

**响应示例**:
```json
{
  "code": 200,
  "data": [
    {
      "id": 1,
      "conferenceId": 1,
      "title": "网络安全产品展",
      "coverImage": "https://example.com/activity.jpg",
      "description": "<p>活动详情...</p>",
      "category": "EXPO",
      "hasCheckin": 1,
      "startTime": "2025-04-15 09:00:00",
      "endTime": "2025-04-15 17:00:00",
      "isPaid": 0,
      "price": 0.00,
      "status": 1,
      "createTime": "2025-04-01 10:00:00"
    }
  ]
}
```

#### 8.3 查看活动详情
```http
GET /api/activity/{id}
```

#### 8.4 创建活动
```http
POST /api/activity
```

#### 8.5 更新活动
```http
PUT /api/activity
```

#### 8.6 删除活动
```http
DELETE /api/activity/{id}
```

#### 8.7 报名参加活动（支持渠道溯源）
```http
POST /api/activity/join
Content-Type: application/json

{
  "userId": 1,
  "activityId": 1,
  "sourceType": "WEB",
  "referralCode": "PROMO_2025_SPRING"
}
```

**参数说明**:
- `userId`: 用户ID（必填）
- `activityId`: 活动ID（必填）
- `sourceType`: 报名渠道来源（可选，默认WEB）
  - `WEB`: 官网报名
  - `MP`: 小程序报名
  - `QR`: 二维码扫码报名
  - `PROMO`: 推广链接报名
  - `OFFLINE`: 线下报名
- `referralCode`: 推荐码/推广码（可选），用于精细化渠道追踪

**响应示例**:
```json
{
  "code": 200,
  "message": "报名成功"
}
```

**功能说明**:
- 免费活动直接报名成功
- 付费活动需要先创建订单并支付
- 自动记录报名渠道到 `activity_participations.source_type`
- 可通过推荐码区分不同推广活动的效果

#### 8.8 查询参与状态
```http
GET /api/activity/{id}/status?userId=1
```

#### 8.9 点赞活动
```http
POST /api/activity/like
Content-Type: application/json

{
  "userId": 1,
  "targetId": 1,
  "targetType": "ACTIVITY"
}
```

#### 8.10 评论活动
```http
POST /api/activity/comment
Content-Type: application/json

{
  "userId": 1,
  "targetId": 1,
  "targetType": "ACTIVITY",
  "content": "活动很精彩！"
}
```

#### 8.11 获取活动评论
```http
GET /api/activity/{id}/comments
```

#### 8.12 获取活动报名渠道统计（渠道溯源）
```http
GET /api/activity/{id}/channel-statistics
```

**功能说明**:
- 统计该活动各渠道的报名人数和占比
- 用于分析推广渠道效果
- 管理员可据此优化推广策略

**响应示例**:
```json
{
  "code": 200,
  "message": "查询成功",
  "data": [
    {
      "channelType": "WEB",
      "channelName": "官网报名",
      "count": 150,
      "percentage": 50.0
    },
    {
      "channelType": "MP",
      "channelName": "小程序报名",
      "count": 90,
      "percentage": 30.0
    },
    {
      "channelType": "QR",
      "channelName": "二维码扫码",
      "count": 40,
      "percentage": 13.33
    },
    {
      "channelType": "PROMO",
      "channelName": "推广链接",
      "count": 20,
      "percentage": 6.67
    }
  ]
}
```

**字段说明**:
- `channelType`: 渠道类型标识
- `channelName`: 渠道中文名称
- `count`: 该渠道报名人数
- `percentage`: 该渠道占比（保留2位小数）

**数据按报名人数降序排列**

#### 8.13 获取活动综合统计
```http
GET /api/activity/{id}/statistics
```

**功能说明**:
- 统计活动的全面数据：报名人数、点赞数、评论数、名额使用情况等
- 适用于活动管理后台、数据分析页面

**响应示例**:
```json
{
  "code": 200,
  "message": "查询成功",
  "data": {
    "activityId": 5,
    "activityTitle": "网络安全产品展",
    "participantCount": 300,
    "likeCount": 156,
    "commentCount": 48,
    "status": 1,
    "isPaid": false,
    "maxParticipants": 500,
    "remainingQuota": 200,
    "registrationRate": 60.0
  }
}
```

**字段说明**:
- `viewCount`: 浏览量 🆕
- `participantCount`: 报名人数（总计）
- `likeCount`: 点赞数
- `shareCount`: 分享次数 🆕
- `commentCount`: 评论数
- `favoriteCount`: 收藏次数 🆕
- `status`: 活动状态（0=报名中, 1=进行中, 2=已结束）
- `isPaid`: 是否收费
- `price`: 价格（如果收费）
- `maxParticipants`: 最大名额（如果有限制）
- `remainingQuota`: 剩余名额
- `registrationRate`: 报名率（%，保留2位小数）

**应用场景**:
- 管理后台：展示活动数据概览
- 活动详情页：显示实时报名情况
- 数据分析：评估活动热度和效果

#### 8.14 记录活动浏览 🆕
```http
POST /api/activity/view
Content-Type: application/json

{
  "userId": 1,
  "activityId": 100
}
```

**响应示例**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null
}
```

**说明**:
- 记录用户浏览活动的行为
- `userId`: 可为空（游客浏览）
- 自动记录到 `interaction_logs` 表（actionType='VIEW'）
- 前端应在打开活动详情页时自动调用此接口

#### 8.15 收藏/取消收藏活动 🆕
```http
POST /api/activity/favorite
Content-Type: application/json

{
  "userId": 1,
  "activityId": 100
}
```

**响应示例**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "isFavorited": true,
    "favoriteCount": 10
  }
}
```

**说明**:
- 切换收藏状态（已收藏→取消，未收藏→收藏）
- `isFavorited`: true=已收藏, false=已取消
- `favoriteCount`: 当前总收藏数
- 自动记录到 `interaction_logs` 表（actionType='FAVORITE'）

#### 8.16 转发活动到社区 🆕
```http
POST /api/activity/share
Content-Type: application/json

{
  "userId": 1,
  "conferenceId": 1,
  "targetId": 1,
  "content": "这个活动很有意思，推荐给大家！",
  "topicId": 2
}
```

**响应示例**:
```json
{
  "code": 200,
  "message": "转发成功",
  "data": null
}
```

**说明**:
- 将活动转发到云上社区，创建一条转发帖子
- `content`: 转发语（可选）
- `topicId`: 关联话题ID（可选）
- 自动记录分享行为到 `interaction_logs` 表

#### 8.17 生成活动海报 🆕
```http
POST /api/activity/poster
Content-Type: application/json

{
  "targetId": 1,
  "userId": 1
}
```

**响应示例**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": "http://localhost:9000/xihuconference/posters/activity_1_1732742400000.png"
}
```

**说明**:
- 生成包含活动信息和二维码的海报图片
- 海报包含：活动封面、标题、二维码、品牌信息
- 二维码扫描后跳转到活动详情页
- `userId`: 用户ID（可选，用于统计）
- 自动记录分享行为到 `interaction_logs` 表

**海报布局**:
```
┌──────────────────────┐
│                      │
│   活动封面图片        │
│   (750x500)          │
│                      │
├──────────────────────┤
│                      │
│   活动标题（多行）    │
│                      │
├──────────────────────┤
│                      │
│      ┌──────┐        │
│      │ QR码 │        │
│      └──────┘        │
│    扫码查看详情      │
│                      │
├──────────────────────┤
│  西湖论剑·数字安全大会 │
└──────────────────────┘
```

---

### 9️⃣ 展商管理 (/api/exhibitor)

#### 9.1 分页查询展商
```http
GET /api/exhibitor/page?current=1&size=10
```

#### 9.2 获取展商列表
```http
GET /api/exhibitor/list?conferenceId=1
```

**响应示例**:
```json
{
  "code": 200,
  "data": [
    {
      "id": 1,
      "conferenceId": 1,
      "name": "阿里云",
      "logoUrl": "https://example.com/logo.jpg",
      "videoUrl": "https://example.com/video.mp4",
      "posterUrl": "https://example.com/poster.jpg",
      "introArticle": "<p>公司介绍...</p>",
      "boothLocation": "A01展位"
    }
  ]
}
```

#### 9.3 查看展商详情
```http
GET /api/exhibitor/{id}
```

#### 9.4 创建展商
```http
POST /api/exhibitor
```

#### 9.5 更新展商
```http
PUT /api/exhibitor
```

#### 9.6 删除展商
```http
DELETE /api/exhibitor/{id}
```

#### 9.7 获取展商产品列表
```http
GET /api/exhibitor/{exhibitorId}/products
```

#### 9.8 查看展商完整信息（含产品）
```http
GET /api/exhibitor/{id}/detail
```

#### 9.9 申请试用产品
```http
POST /api/exhibitor/trial/apply
Content-Type: application/json

{
  "userId": 1,
  "productId": 1,
  "contactInfo": "13800138000",
  "trialPurpose": "测试使用"
}
```

---

### 🔟 订单管理 (/api/order)

#### 10.1 创建订单
```http
POST /api/order/create
Content-Type: application/json

{
  "userId": 1,
  "activityId": 1,
  "quantity": 1,
  "totalPrice": 99.00
}
```

**响应示例**:
```json
{
  "code": 200,
  "data": {
    "orderNo": "ORD20250415001",
    "userId": 1,
    "activityId": 1,
    "quantity": 1,
    "totalPrice": 99.00,
    "status": 0,
    "createTime": "2025-04-15 10:00:00"
  }
}
```

#### 10.2 支付订单（模拟支付 - 已废弃）
```http
POST /api/order/pay
Content-Type: application/json

{
  "orderNo": "ORDER20251128103045000001"
}
```

**说明**: 此接口为模拟支付，已废弃。生产环境请使用支付宝支付接口。

#### 10.3 我的订单列表
```http
GET /api/order/my?userId=1
```

#### 10.4 根据订单号查询
```http
GET /api/order/{orderNo}
```

---

### 🔟① 支付宝支付 (/api/alipay)

#### 10.5 创建PC端支付
```http
POST /api/alipay/pay/pc
Content-Type: application/json

{
  "orderNo": "ORDER20251128103045000001"
}
```

**响应示例**:
```json
{
  "code": 200,
  "msg": "success",
  "data": "<form name='punchout_form' method='post' action='https://openapi-sandbox.dl.alipaydev.com/gateway.do'>...</form><script>document.forms[0].submit();</script>"
}
```

**前端处理**:
```javascript
// 方法1：直接渲染HTML（会自动跳转）
document.body.innerHTML = response.data

// 方法2：新窗口打开
const newWindow = window.open()
newWindow.document.write(response.data)
newWindow.document.close()
```

#### 10.6 创建移动端H5支付
```http
POST /api/alipay/pay/wap
Content-Type: application/json

{
  "orderNo": "ORDER20251128103045000001"
}
```

**说明**: 用于手机浏览器中的支付，响应格式同PC端。

#### 10.7 支付宝异步通知（回调）
```http
POST /api/alipay/notify
```

**说明**: 
- 此接口由支付宝服务器自动调用，无需前端调用
- 用于接收支付结果并更新订单状态
- 验证签名后自动创建活动参与记录

**回调参数**（部分）:
- `out_trade_no`: 商户订单号
- `trade_no`: 支付宝交易号
- `trade_status`: 交易状态（TRADE_SUCCESS/TRADE_FINISHED）
- `total_amount`: 交易金额

#### 10.8 支付宝同步跳转
```http
GET /api/alipay/return
```

**说明**: 
- 支付完成后浏览器跳转地址
- 用于展示支付结果页面
- 3秒后自动跳转到订单列表页

#### 10.9 查询订单支付状态
```http
GET /api/alipay/query/{orderNo}
```

**响应示例**:
```json
{
  "code": 200,
  "msg": "success",
  "data": "TRADE_SUCCESS"
}
```

**交易状态说明**:
- `WAIT_BUYER_PAY`: 交易创建，等待买家付款
- `TRADE_CLOSED`: 未付款交易超时关闭
- `TRADE_SUCCESS`: 交易支付成功
- `TRADE_FINISHED`: 交易结束，不可退款

#### 10.10 支付流程图

```
创建订单 (/api/order/create)
    ↓
获取订单号
    ↓
发起支付 (/api/alipay/pay/pc 或 /api/alipay/pay/wap)
    ↓
渲染支付表单HTML
    ↓
自动跳转到支付宝收银台
    ↓
用户登录沙箱账号支付
    ↓
支付完成
    ├─ 同步跳转: /api/alipay/return (展示结果)
    └─ 异步通知: /api/alipay/notify (更新订单)
         ↓
    订单状态更新为已支付
         ↓
    自动创建活动参与记录
```

**测试账号（沙箱）**:
- 买家账号: 从支付宝沙箱获取
- 登录密码: 111111
- 支付密码: 111111

**配置说明**: 详见 `支付宝沙箱集成文档.md`

---

### 1️⃣1️⃣ 社区互动 (/api/community)

#### 11.1 获取动态流
```http
GET /api/community/feed?conferenceId=1&current=1&size=10
```

**响应示例**:
```json
{
  "code": 200,
  "data": {
    "records": [
      {
        "id": 1,
        "userId": 1,
        "nickname": "张三",
        "avatarUrl": "https://example.com/avatar.jpg",
        "content": "今天的主论坛太精彩了！",
        "images": ["https://example.com/img1.jpg"],
        "topicId": 1,
        "topicTitle": "主论坛",
        "likeCount": 50,
        "commentCount": 10,
        "createTime": "2025-04-15 10:00:00"
      }
    ],
    "total": 100
  }
}
```

#### 11.2 发布动态
```http
POST /api/community/publish
Content-Type: application/json

{
  "userId": 1,
  "conferenceId": 1,
  "content": "今天的主论坛太精彩了！",
  "images": ["https://example.com/img1.jpg"],
  "topicId": 1
}
```

#### 11.3 转发动态
```http
POST /api/community/repost
Content-Type: application/json

{
  "userId": 1,
  "originalPostId": 1,
  "comment": "很有启发"
}
```

#### 11.4 点赞动态
```http
POST /api/community/like
Content-Type: application/json

{
  "userId": 1,
  "targetId": 1,
  "targetType": "POST"
}
```

#### 11.5 评论动态
```http
POST /api/community/comment
Content-Type: application/json

{
  "userId": 1,
  "targetId": 1,
  "targetType": "POST",
  "content": "说得很有道理！"
}
```

#### 11.6 获取动态评论列表
```http
GET /api/community/comments/{postId}
```

#### 11.7 获取热门话题
```http
GET /api/community/topics?conferenceId=1
```

---

### 1️⃣2️⃣ 直播管理 (/api/live) 🆕

#### 12.1 上传直播封面图片 🆕
```http
POST /api/live/upload-cover
Content-Type: multipart/form-data

file: (binary)
```

**请求说明**:
- 只能上传图片文件（image/*）
- 最大文件大小：5MB
- 文件保存到：`replays/images/` 目录

**响应示例**:
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": "http://localhost:9000/xihu-conference/replays/images/abc-123.jpg"
}
```

#### 12.2 创建直播流 🆕
```http
POST /api/live/stream/create
Content-Type: application/json

{
  "conferenceId": 1,
  "title": "2025西湖论剑开幕式",
  "coverImg": "http://localhost:9000/xihu-conference/replays/images/cover.jpg"
}
```

**响应示例**:
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": {
    "liveId": 8,
    "conferenceId": 1,
    "title": "2025西湖论剑开幕式",
    "coverImg": "http://localhost:9000/xihu-conference/replays/images/cover.jpg",
    "streamKey": "b60b7b9f3b404xxx_8",
    "rtmpPushUrl": "rtmp://localhost:1935/live/stream_8?key=b60b7b9f3b404xxx_8",
    "rtmpPlayUrl": "rtmp://localhost:1935/live/stream_8",
    "hlsPlayUrl": "http://localhost:8080/live/stream_8.m3u8",
    "flvPlayUrl": "http://localhost:8080/live/stream_8.flv",
    "status": 0,
    "viewerCount": 0
  }
}
```

**说明**:
- `status`: 0=预告（未开始）
- `rtmpPushUrl`: 用于 OBS 推流的地址
- `hlsPlayUrl`: 用于前端播放的 HLS 地址（实时播放）

#### 12.3 开始直播 🆕
```http
POST /api/live/stream/{id}/start
```

**响应示例**:
```json
{
  "code": 200,
  "msg": "直播已开始"
}
```

**说明**:
- 更新数据库 `status = 1`（直播中）
- 前端可以开始使用 `hlsPlayUrl` 播放实时流

#### 12.4 结束直播 🆕
```http
POST /api/live/stream/{id}/stop
```

**响应示例**:
```json
{
  "code": 200,
  "msg": "直播已结束"
}
```

**说明**:
- 更新数据库 `status = 2`（回放）
- 异步处理录制文件：
  - 等待 SRS 完成文件写入（10秒）
  - 从 `srs-records/live/` 目录查找录制文件
  - 上传到 MinIO `replays/videos/` 目录
  - 更新 `video_url` 为 MinIO 地址

#### 12.5 获取直播列表
```http
GET /api/live/streams?conferenceId=1&status=1
```

**参数说明**:
- `conferenceId`: 会议ID（可选）
- `status`: 直播状态（可选，0=预告, 1=直播中, 2=回放）

**响应示例**:
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": [
    {
      "id": 8,
      "conferenceId": 1,
      "title": "2025西湖论剑开幕式",
      "coverImg": "http://localhost:9000/xihu-conference/replays/images/cover.jpg",
      "videoUrl": "http://localhost:8080/live/stream_8.m3u8",
      "pushUrl": "rtmp://localhost:1935/live/stream_8?key=xxx",
      "status": 1,
      "viewCount": 1523,
      "likeCount": 89,
      "createTime": "2025-12-07 10:00:00",
      "startTime": "2025-12-07 10:05:00"
    }
  ]
}
```

#### 12.6 获取直播详情 🆕
```http
GET /api/live/{id}
```

**响应示例**:
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": {
    "id": 8,
    "conferenceId": 1,
    "title": "2025西湖论剑开幕式",
    "coverImg": "http://localhost:9000/xihu-conference/replays/images/cover.jpg",
    "videoUrl": "http://localhost:9000/xihu-conference/replays/videos/live_8_1733558400000.flv",
    "pushUrl": "rtmp://localhost:1935/live/stream_8?key=xxx",
    "status": 2,
    "viewCount": 2456,
    "likeCount": 156,
    "createTime": "2025-12-07 10:00:00",
    "startTime": "2025-12-07 10:05:00",
    "endTime": "2025-12-07 12:00:00"
  }
}
```

**说明**:
- 查看直播详情时自动增加观看数（`view_count + 1`）
- `videoUrl` 在直播结束后会更新为 MinIO 存储地址

#### 12.7 删除直播 🆕
```http
DELETE /api/live/{id}
```

**响应示例**:
```json
{
  "code": 200,
  "msg": "删除成功"
}
```

#### 12.8 点赞直播 🆕
```http
POST /api/live/{id}/like?userId=1
```

**响应示例**:
```json
{
  "code": 200,
  "msg": "点赞成功",
  "data": 157
}
```

**说明**:
- 返回的 `data` 是点赞后的总点赞数

#### 12.9 转发直播到社区 🆕
```http
POST /api/live/share
Content-Type: application/json

{
  "userId": 1,
  "conferenceId": 1,
  "targetId": 8,
  "content": "正在观看西湖论剑开幕式直播，非常精彩！",
  "topicId": 3
}
```

**响应示例**:
```json
{
  "code": 200,
  "msg": "转发成功",
  "data": null
}
```

**说明**:
- 将直播转发到云上社区，创建一条转发帖子
- `content`: 转发语（可选）
- `topicId`: 关联话题ID（可选）
- 自动记录分享行为到 `interaction_logs` 表
- **奖励 20 积分**（直播转发打卡）

#### 12.10 生成直播海报 🆕
```http
POST /api/live/poster
Content-Type: application/json

{
  "targetId": 8,
  "userId": 1
}
```

**响应示例**:
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": "http://localhost:9000/xihu-conference/posters/live_8_1733558400000.png"
}
```

**说明**:
- 生成包含直播信息和二维码的海报图片
- 海报包含：直播封面、标题、二维码、品牌信息
- 二维码扫描后跳转到直播详情页
- `userId`: 用户ID（可选，用于统计）
- 自动记录分享行为到 `interaction_logs` 表

#### 12.11 WebSocket 实时互动 🆕

**连接地址**:
```
ws://localhost:8088/ws
```

**订阅直播间消息**:
```javascript
// 使用 SockJS + STOMP
const socket = new SockJS('http://localhost:8088/ws');
const stompClient = Stomp.over(socket);

stompClient.connect({}, function(frame) {
  // 订阅直播间消息
  stompClient.subscribe('/topic/live/8', function(message) {
    const data = JSON.parse(message.body);
    console.log('收到消息:', data);
  });
  
  // 订阅在线用户列表
  stompClient.subscribe('/topic/live/8/users', function(message) {
    const users = JSON.parse(message.body);
    console.log('在线用户:', users);
  });
});
```

**发送聊天消息**:
```javascript
stompClient.send('/app/live/8/chat', {}, JSON.stringify({
  userId: 1,
  username: '张三',
  content: '主持人讲得太好了！'
}));
```

**点赞操作**:
```javascript
stompClient.send('/app/live/8/like', {}, JSON.stringify({
  userId: 1
}));
```

**WebSocket 消息类型**:
- `CHAT`: 聊天消息
- `LIKE`: 点赞通知
- `JOIN`: 用户加入
- `LEAVE`: 用户离开
- `SYSTEM`: 系统消息

---

### 直播功能技术架构 🎯

**流媒体服务**: SRS 5.0.213
- RTMP 推流端口: 1935
- HTTP-FLV 端口: 8080
- API 端口: 1985
- 录制目录: `srs-records/live/`

**存储服务**: MinIO
- 封面图片: `replays/images/`
- 录制视频: `replays/videos/`

**实时通信**: WebSocket (SockJS + STOMP)
- 支持聊天、点赞、用户列表等实时功能

**数据库表**: `live_replays`
| 字段 | 说明 |
|------|------|
| id | 直播ID |
| conference_id | 会议ID |
| title | 直播标题 |
| cover_img | 封面图片URL |
| video_url | 视频地址（直播中为HLS地址，回放为MinIO地址） |
| push_url | RTMP推流地址 |
| status | 状态（0=预告, 1=直播中, 2=回放） |
| view_count | 观看次数 |
| like_count | 点赞数 |

**完整工作流程**:
1. 上传封面 → `POST /api/live/upload-cover`
2. 创建直播 → `POST /api/live/stream/create` 获取推流地址
3. OBS推流 → 使用 `rtmpPushUrl` 推流
4. 开始直播 → `POST /api/live/stream/{id}/start`
5. 前端播放 → 使用 `hlsPlayUrl` 播放（HLS协议）
6. 实时互动 → WebSocket 聊天、点赞
7. 结束直播 → `POST /api/live/stream/{id}/stop`
8. 录制上传 → 自动上传到 MinIO（异步，约10秒）
9. 观看回放 → `video_url` 更新为 MinIO 地址

---

### 1️⃣3️⃣ 参会指南 (/api/guide)

#### 13.1 获取指南列表
```http
GET /api/guide/list?conferenceId=1&category=TRAFFIC
```

**参数说明**:
- `category`: 指南分类 (TRAFFIC=交通, HOTEL=酒店, FOOD=餐饮, FAQ=常见问题)

**响应示例**:
```json
{
  "code": 200,
  "data": [
    {
      "id": 1,
      "conferenceId": 1,
      "category": "TRAFFIC",
      "title": "如何到达会场",
      "content": "<p>详细说明...</p>",
      "sortOrder": 1,
      "createTime": "2025-04-01 10:00:00"
    }
  ]
}
```

#### 13.2 查看指南详情
```http
GET /api/guide/{id}
```

---

### 1️⃣4️⃣ 精彩瞬间 (/api/media)

#### 14.1 获取图片/视频列表
```http
GET /api/media/gallery?conferenceId=1&mediaType=IMAGE
```

**参数说明**:
- `mediaType`: 媒体类型 (IMAGE=图片, VIDEO=视频)

**响应示例**:
```json
{
  "code": 200,
  "data": [
    {
      "id": 1,
      "conferenceId": 1,
      "title": "开幕式现场",
      "mediaType": "IMAGE",
      "mediaUrl": "https://example.com/photo1.jpg",
      "thumbUrl": "https://example.com/thumb1.jpg",
      "description": "2025西湖论剑开幕式",
      "shootTime": "2025-04-15 09:00:00",
      "createTime": "2025-04-15 10:00:00"
    }
  ]
}
```

#### 14.2 查看媒体详情
```http
GET /api/media/{id}
```

---

### 1️⃣5️⃣ 资料下载 (/api/material)

#### 15.1 分页查询资料
```http
GET /api/material/page?current=1&size=10&conferenceId=1
```

#### 15.2 获取资料列表
```http
GET /api/material/list?conferenceId=1
```

**响应示例**:
```json
{
  "code": 200,
  "data": [
    {
      "id": 1,
      "conferenceId": 1,
      "title": "大会议程手册",
      "coverImg": "http://localhost:9000/xihu-conference/images/handbook-cover.jpg",
      "fileUrl": "http://localhost:9000/xihu-conference/files/handbook.pdf",
      "fileType": "PDF",
      "downloadCount": 1580,
      "createTime": "2025-04-01 10:00:00"
    }
  ]
}
```

#### 15.3 查看资料详情（自动增加下载次数）
```http
GET /api/material/{id}
```

#### 15.4 创建资料
```http
POST /api/material
```

#### 15.5 更新资料
```http
PUT /api/material
```

#### 15.6 删除资料
```http
DELETE /api/material/{id}
```

#### 15.7 记录下载
```http
POST /api/material/download/{id}
```

---

### 1️⃣6️⃣ 积分管理 (/api/points)

#### 16.1 获取用户积分余额
```http
GET /api/points/balance/{userId}
```

**响应示例**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": 100
}
```

#### 16.2 获取用户积分流水
```http
GET /api/points/logs?userId=1&current=1&size=10
```

**参数说明**:
- `userId`: 用户ID
- `current`: 当前页码（默认1）
- `size`: 每页数量（默认10）

**响应示例**:
```json
{
  "code": 200,
  "data": {
    "records": [
      {
        "id": 1,
        "userId": 1,
        "changeType": 1,
        "amount": 10,
        "description": "每日签到",
        "createTime": "2025-11-28 10:00:00"
      },
      {
        "id": 2,
        "userId": 1,
        "changeType": 3,
        "amount": 5,
        "description": "分享活动",
        "createTime": "2025-11-28 11:00:00"
      },
      {
        "id": 3,
        "userId": 1,
        "changeType": 2,
        "amount": -100,
        "description": "抽奖消费",
        "createTime": "2025-11-28 12:00:00"
      }
    ],
    "total": 3,
    "size": 10,
    "current": 1
  }
}
```

**变动类型说明**:
- `changeType = 1`: 签到获得积分
- `changeType = 2`: 抽奖消费积分
- `changeType = 3`: 分享获得积分

#### 16.3 每日签到
```http
POST /api/points/checkin?userId=1
```

**响应示例（成功）**:
```json
{
  "code": 200,
  "message": "签到成功，获得10积分！",
  "data": null
}
```

**响应示例（已签到）**:
```json
{
  "code": 500,
  "message": "今天已经签到过了",
  "data": null
}
```

**说明**:
- 每日签到可获得10积分
- 每天只能签到一次（基于LocalDate判断）
- 自动创建积分流水记录

#### 16.4 获取用户积分统计
```http
GET /api/points/stats/{userId}
```

**响应示例**:
```json
{
  "code": 200,
  "data": {
    "balance": 100,
    "todayPoints": 15,
    "totalEarned": 250,
    "totalSpent": 150
  }
}
```

**字段说明**:
- `balance`: 当前积分余额
- `todayPoints`: 今日获得积分
- `totalEarned`: 累计获得积分
- `totalSpent`: 累计消费积分

---

### 1️⃣7️⃣ 抽奖管理 (/api/lottery)

#### 17.1 获取大会奖品列表
```http
GET /api/lottery/prizes?conferenceId=1
```

**响应示例**:
```json
{
  "code": 200,
  "data": [
    {
      "id": 1,
      "conferenceId": 1,
      "name": "一等奖 - MacBook Pro",
      "imageUrl": "http://example.com/macbook.jpg",
      "pointsCost": 100,
      "stock": 2,
      "probability": 0.01,
      "createTime": "2025-11-28 10:00:00"
    },
    {
      "id": 2,
      "conferenceId": 1,
      "name": "二等奖 - iPad",
      "imageUrl": "http://example.com/ipad.jpg",
      "pointsCost": 100,
      "stock": 5,
      "probability": 0.05,
      "createTime": "2025-11-28 10:00:00"
    },
    {
      "id": 3,
      "conferenceId": 1,
      "name": "三等奖 - 机械键盘",
      "imageUrl": "http://example.com/keyboard.jpg",
      "pointsCost": 100,
      "stock": 20,
      "probability": 0.15,
      "createTime": "2025-11-28 10:00:00"
    }
  ]
}
```

**字段说明**:
- `pointsCost`: 抽奖消耗积分（固定100）
- `stock`: 库存数量（0表示已抽完）
- `probability`: 中奖概率（0.01=1%, 0.05=5%）

#### 17.2 执行抽奖
```http
POST /api/lottery/draw?userId=1&conferenceId=1
```

**响应示例（中奖）**:
```json
{
  "code": 200,
  "data": {
    "isWin": true,
    "prize": {
      "id": 3,
      "name": "三等奖 - 机械键盘",
      "imageUrl": "http://example.com/keyboard.jpg"
    },
    "message": "恭喜中奖：三等奖 - 机械键盘"
  }
}
```

**响应示例（未中奖）**:
```json
{
  "code": 200,
  "data": {
    "isWin": false,
    "prize": null,
    "message": "很遗憾，未中奖"
  }
}
```

**响应示例（积分不足）**:
```json
{
  "code": 500,
  "message": "积分不足，需要100积分",
  "data": null
}
```

**说明**:
- 每次抽奖消耗100积分
- 基于概率随机抽取奖品
- 自动扣除积分并创建抽奖记录
- 中奖后自动减少奖品库存
- 奖品库存为0时不参与抽奖

#### 17.3 获取用户抽奖记录
```http
GET /api/lottery/records?userId=1&current=1&size=10
```

**响应示例**:
```json
{
  "code": 200,
  "data": {
    "records": [
      {
        "id": 1,
        "userId": 1,
        "prizeId": 3,
        "isWin": true,
        "createTime": "2025-11-28 12:00:00"
      },
      {
        "id": 2,
        "userId": 1,
        "prizeId": null,
        "isWin": false,
        "createTime": "2025-11-28 12:05:00"
      }
    ],
    "total": 2,
    "size": 10,
    "current": 1
  }
}
```

**字段说明**:
- `isWin`: 是否中奖
- `prizeId`: 中奖奖品ID（未中奖为null）

#### 17.4 获取抽奖统计
```http
GET /api/lottery/stats/{userId}
```

**响应示例**:
```json
{
  "code": 200,
  "data": {
    "totalDraws": 10,
    "winCount": 3,
    "winRate": 30.0
  }
}
```

**字段说明**:
- `totalDraws`: 总抽奖次数
- `winCount`: 中奖次数
- `winRate`: 中奖率（百分比）

---

### 1️⃣8️⃣ 文件上传 (/api/upload)

#### 18.1 上传图片
```http
POST /api/upload/image
Content-Type: multipart/form-data

Body:
  file: [选择图片文件]
```

**限制**:
- 文件类型: 必须是图片 (image/*)
- 文件大小: 最大 5MB

**响应示例**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "url": "http://localhost:9000/xihu-conference/images/7a8f9c2e-xxxx.jpg",
    "fileName": "原始文件名.jpg"
  }
}
```

#### 18.2 上传视频
```http
POST /api/upload/video
Content-Type: multipart/form-data

Body:
  file: [选择视频文件]
```

**限制**:
- 文件类型: 必须是视频 (video/*)
- 文件大小: 最大 100MB

**响应示例**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "url": "http://localhost:9000/xihu-conference/videos/uuid-xxxx.mp4",
    "fileName": "宣传视频.mp4"
  }
}
```

#### 18.3 上传文件（通用）
```http
POST /api/upload/file
Content-Type: multipart/form-data

Body:
  file: [选择文件]
```

**限制**:
- 文件类型: 任意类型
- 文件大小: 最大 50MB

**响应示例**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "url": "http://localhost:9000/xihu-conference/files/uuid-xxxx.pdf",
    "fileName": "白皮书.pdf"
  }
}
```

#### 18.4 删除文件
```http
DELETE /api/upload?fileName=images/uuid-xxxx.jpg
```

**请求参数**:
- `fileName`: 文件路径（从MinIO返回的完整路径中提取）

**响应示例**:
```json
{
  "code": 200,
  "message": "删除成功"
}
```

**使用流程示例**:

**场景1: 创建带海报和视频的大会**
```javascript
// 1. 上传海报
POST /api/upload/image
返回: {"url": "http://localhost:9000/.../images/abc.jpg"}

// 2. 上传宣传视频
POST /api/upload/video
返回: {"url": "http://localhost:9000/.../videos/xyz.mp4"}

// 3. 创建大会
POST /api/conference
{
  "posterUrl": "http://localhost:9000/.../images/abc.jpg",
  "promoVideoUrl": "http://localhost:9000/.../videos/xyz.mp4",
  ...
}
```

**场景2: 创建带封面的资料**
```javascript
// 1. 上传封面图
POST /api/upload/image
返回: {"url": "http://localhost:9000/.../images/cover.jpg"}

// 2. 上传PDF
POST /api/upload/file
返回: {"url": "http://localhost:9000/.../files/doc.pdf"}

// 3. 创建资料
POST /api/material
{
  "coverImg": "http://localhost:9000/.../images/cover.jpg",
  "fileUrl": "http://localhost:9000/.../files/doc.pdf",
  ...
}
```

---

### 1️⃣9️⃣ 打卡功能 (/api/checkin)

#### 19.1 拍照打卡（线下参会者）
```http
POST /api/checkin/photo
Content-Type: application/json

{
  "userId": 1,
  "conferenceId": 1,
  "imageUrl": "http://localhost:9000/xihu-conference/images/checkin-uuid-xxx.jpg",
  "location": "杭州国际博览中心"
}
```

**功能说明**:
- 线下参会者拍照打卡
- 每日只能打卡一次
- 打卡成功奖励 **50积分**
- 使用Redis防重复打卡
- 自动创建Post记录(内容: "已在 [location] 完成打卡")

**响应示例**:
```json
{
  "code": 200,
  "message": "打卡成功，获得50积分",
  "data": {
    "id": 123,
    "userId": 1,
    "conferenceId": 1,
    "content": "已在 杭州国际博览中心 完成打卡",
    "images": "http://localhost:9000/xihu-conference/images/checkin-uuid-xxx.jpg",
    "createTime": "2025-04-15 14:30:00"
  }
}
```

**错误响应**:
```json
{
  "code": 400,
  "message": "今日已打卡，请明天再来"
}
```

#### 19.2 直播转发打卡（线上参会者）
```http
POST /api/checkin/live-share
Content-Type: application/json

{
  "userId": 1,
  "conferenceId": 1,
  "liveId": 5,
  "shareType": "WECHAT"
}
```

**功能说明**:
- 线上参会者转发直播完成打卡
- 每场直播只能打卡一次
- 打卡成功奖励 **20积分**
- 使用Redis防重复打卡
- 自动创建转发Post记录

**请求参数**:
- `userId`: 用户ID
- `conferenceId`: 大会ID
- `liveId`: 直播ID
- `shareType`: 转发类型(WECHAT=微信, MOMENTS=朋友圈, QQ, WEIBO)

**响应示例**:
```json
{
  "code": 200,
  "message": "转发打卡成功，获得20积分",
  "data": {
    "id": 124,
    "userId": 1,
    "conferenceId": 1,
    "content": "正在观看直播",
    "isRepost": 1,
    "refType": "LIVE",
    "refId": 5,
    "createTime": "2025-04-15 15:00:00"
  }
}
```

**错误响应**:
```json
{
  "code": 400,
  "message": "该直播已转发打卡，请勿重复操作"
}
```

#### 19.3 查询今日打卡状态
```http
GET /api/checkin/status?userId=1
```

**响应示例**:
```json
{
  "code": 200,
  "data": {
    "hasCheckedInToday": true,
    "checkInTime": "2025-04-15 14:30:00"
  }
}
```

**字段说明**:
- `hasCheckedInToday`: 今日是否已打卡(拍照打卡)
- `checkInTime`: 打卡时间(如果已打卡)

---

### 2️⃣0️⃣ 成果展示 (/api/achievements)

#### 20.1 获取白皮书列表
```http
GET /api/achievements/papers?conferenceId=1
```

**响应示例**:
```json
{
  "code": 200,
  "data": [
    {
      "id": 1,
      "conferenceId": 1,
      "title": "2025数字安全白皮书",
      "coverImg": "http://localhost:9000/xihu-conference/images/whitepaper-cover.jpg",
      "fileUrl": "http://localhost:9000/xihu-conference/files/whitepaper.pdf",
      "fileType": "WHITEPAPER",
      "downloadCount": 500,
      "createTime": "2025-04-01 10:00:00"
    }
  ]
}
```

#### 19.2 获取产品列表
```http
GET /api/achievements/products?conferenceId=1
```

#### 19.3 获取书籍列表
```http
GET /api/achievements/books?conferenceId=1
```

#### 19.4 记录下载
```http
POST /api/achievements/download
Content-Type: application/json

{
  "id": 1
}
```

#### 19.5 查看详情
```http
GET /api/achievements/{id}
```

#### 19.6 创建成果
```http
POST /api/achievements
Content-Type: application/json

{
  "conferenceId": 1,
  "title": "2025数字安全白皮书",
  "fileUrl": "https://example.com/whitepaper.pdf",
  "fileType": "WHITEPAPER"
}
```

#### 19.7 更新成果
```http
PUT /api/achievements
```

#### 19.8 删除成果
```http
DELETE /api/achievements/{id}
```

---

### 2️⃣0️⃣ 订单管理补充接口 (/api/order, /api/alipay)

#### 20.1 取消订单（用户主动取消）
```http
POST /api/order/cancel/{orderNo}
```

**功能说明**:
- 用户主动取消待支付订单
- 仅限状态为 `0`(待支付) 的订单
- 订单状态更新为 `2`(已取消)

**路径参数**:
- `orderNo`: 订单编号 (如: `20250415143000123456`)

**响应示例**:
```json
{
  "code": 200,
  "message": "订单已取消"
}
```

**错误响应**:
```json
{
  "code": 400,
  "message": "订单不存在或状态异常"
}
```

#### 20.2 订单退款（支付宝退款）
```http
POST /api/alipay/refund
Content-Type: application/json

{
  "orderNo": "20250415143000123456",
  "refundReason": "活动取消"
}
```

**功能说明**:
- 调用支付宝退款API进行全额退款
- 仅限状态为 `1`(已支付) 的订单
- 退款成功后订单状态更新为 `4`(已退款)
- 支持部分退款和全额退款

**请求参数**:
- `orderNo`: 订单编号
- `refundReason`: 退款原因(可选)

**响应示例**:
```json
{
  "code": 200,
  "message": "退款成功",
  "data": {
    "orderNo": "20250415143000123456",
    "refundAmount": 99.00,
    "refundTime": "2025-04-15 16:30:00"
  }
}
```

**错误响应**:
```json
{
  "code": 500,
  "message": "退款失败: 订单未支付"
}
```

#### 20.3 订单超时自动取消（后台定时任务）

**功能说明**:
- 系统每5分钟执行一次定时任务
- 自动取消超过30分钟未支付的订单
- 订单状态更新为 `3`(已超时)

**定时任务配置**:
```java
@Scheduled(cron = "0 0/5 * * * ?")  // 每5分钟执行一次
public void cancelTimeoutOrders() {
    LocalDateTime timeout = LocalDateTime.now().minusMinutes(30);
    // 查询创建时间超过30分钟且状态为0(待支付)的订单
    // 更新状态为3(已超时)
}
```

**订单状态码完整说明**:
- `0` = 待支付 (创建订单后的初始状态)
- `1` = 已支付 (支付成功)
- `2` = 已取消 (用户主动取消)
- `3` = 已超时 (30分钟未支付自动取消)
- `4` = 已退款 (退款成功)

---

## 响应格式规范

### 成功响应
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {}
}
```

### 错误响应
```json
{
  "code": 500,
  "message": "系统异常，请联系管理员",
  "data": null
}
```

### 分页响应
```json
{
  "code": 200,
  "data": {
    "records": [],
    "total": 100,
    "size": 10,
    "current": 1,
    "pages": 10
  }
}
```

---

## 字段映射详解
### 1. Conference (大会届次)

| 数据库字段 | Java 属性 | 类型 | 说明 |
|-----------|----------|------|------|
| id | id | Long | 主键ID |
| year | year | Integer | 大会年份 (2025) |
| name | name | String | 大会全称 |
| theme | theme | String | 年度主题 |
| poster_url | posterUrl | String | 大会海报URL ✅ |
| promo_video_url | promoVideoUrl | String | 大会宣传视频URL ✅ |
| domain_key | domainKey | String | 域名标识 |
| start_date | startDate | LocalDate | 开始日期 |
| end_date | endDate | LocalDate | 结束日期 |
| status | status | Integer | 状态 (0=筹备, 1=进行, 2=归档) |
| create_time | createTime | LocalDateTime | 创建时间 | |
| create_time | createTime | LocalDateTime | 创建时间 |

### 2. User (用户)

| 数据库字段 | Java 属性 | 类型 | 说明 |
|-----------|----------|------|------|
| id | id | Long | 用户ID |
| openid | openid | String | 微信OpenID |
| password | password | String | 密码(加密存储,小程序用户为null) ✅ |
| nickname | nickname | String | 昵称 |
| avatar_url | avatarUrl | String | 头像URL |
| phone | phone | String | 手机号 |
| real_name | realName | String | 真实姓名 |
| company | company | String | 公司名称 |
| department | department | String | 部门 |
| position | position | String | 职位 |
| email | email | String | 邮箱 |
| face_img_url | faceImgUrl | String | 人脸照片URL |
| role_type | roleType | Integer | 角色 (1=观众, 2=学生, 3=嘉宾, 4=媒体) |
| points_balance | pointsBalance | Integer | 积分余额 |
| status | status | Integer | 状态 (0=禁用, 1=正常, 2=冻结) ✅ |
| create_time | createTime | LocalDateTime | 注册时间 |

### 3. Activity (活动)

| 数据库字段 | Java 属性 | 类型 | 说明 |
|-----------|----------|------|------|
| id | id | Long | 活动ID |
| conference_id | conferenceId | Long | 所属大会ID |
| title | title | String | 活动标题 |
| cover_image | coverImage | String | 封面图URL |
| description | description | String | 活动详情(富文本) |
| category | category | String | 分类 (EXPO, FORUM, WORKSHOP) |
| has_checkin | hasCheckin | Boolean | 是否需打卡 |
| start_time | startTime | LocalDateTime | 开始时间 |
| end_time | endTime | LocalDateTime | 结束时间 |
| is_paid | isPaid | Boolean | 是否收费 |
| price | price | BigDecimal | 价格 |
| status | status | Integer | 状态 (0=报名中, 1=进行中, 2=已结束) |
| create_time | createTime | LocalDateTime | 创建时间 |

### 4. ConferenceAgenda (议程)

| 数据库字段 | Java 属性 | 类型 | 说明 |
|-----------|----------|------|------|
| id | id | Long | 议程ID |
| conference_id | conferenceId | Long | 所属大会ID |
| venue_id | venueId | Long | 关联场馆ID |
| title | title | String | 议程标题 |
| tags | tags | String | 标签(逗号分隔) |
| location | location | String | 具体房间/位置 |
| agenda_date | agendaDate | LocalDate | 举办日期 |
| start_time | startTime | LocalTime | 开始时间 |
| end_time | endTime | LocalTime | 结束时间 |
| create_time | createTime | LocalDateTime | 创建时间 |

### 5. Guest (嘉宾)

| 数据库字段 | Java 属性 | 类型 | 说明 |
|-----------|----------|------|------|
| id | id | Long | 嘉宾ID |
| name | name | String | 姓名 |
| avatar_url | avatarUrl | String | 头像URL |
### 6. Material (资料)

| 数据库字段 | Java 属性 | 类型 | 说明 |
|-----------|----------|------|------|
| id | id | Long | 资料ID |
| conference_id | conferenceId | Long | 所属大会ID |
| title | title | String | 资料标题 |
| cover_img | coverImg | String | 封面图URL ✅ |
| file_url | fileUrl | String | 下载地址URL |
| file_type | fileType | String | 文件类型 (PDF, PPT, WHITEPAPER, PRODUCT, BOOK) |
| download_count | downloadCount | Integer | 下载次数 |
| create_time | createTime | LocalDateTime | 上传时间 |

**注意**: 
- `cover_img` 字段用于显示资料封面图
- `file_type` 字段在成果展示模块中有特殊用途:
  - `WHITEPAPER` = 白皮书
  - `PRODUCT` = 产品
  - `BOOK` = 书籍` = 白皮书
- `PRODUCT` = 产品
- `BOOK` = 书籍

### 7. NewsArticle (新闻资讯)

| 数据库字段 | Java 属性 | 类型 | 说明 |
|-----------|----------|------|------|
| id | id | Long | 新闻ID |
| conference_id | conferenceId | Long | 所属大会ID |
| title | title | String | 新闻标题 |
| cover_img | coverImg | String | 封面图URL |
| publisher | publisher | String | 发布方/来源 |
| content | content | String | 新闻正文(富文本) |
| publish_date | publishDate | LocalDate | 发布日期 |
| view_count | viewCount | Integer | 浏览量 |
| create_time | createTime | LocalDateTime | 创建时间 |

### 8. Exhibitor (展商)

| 数据库字段 | Java 属性 | 类型 | 说明 |
|-----------|----------|------|------|
| id | id | Long | 展商ID |
| conference_id | conferenceId | Long | 所属大会ID |
| name | name | String | 展商名称 |
| logo_url | logoUrl | String | Logo URL |
| video_url | videoUrl | String | 视频URL |
| poster_url | posterUrl | String | 海报URL |
| intro_article | introArticle | String | 公司介绍(富文本) |
| booth_location | boothLocation | String | 展位位置 |

### 9. Order (订单)

| 数据库字段 | Java 属性 | 类型 | 说明 |
|-----------|----------|------|------|
| id | id | Long | 订单ID |
| order_no | orderNo | String | 订单号 |
| user_id | userId | Long | 用户ID |
| activity_id | activityId | Long | 活动ID |
| quantity | quantity | Integer | 数量 |
| total_price | totalPrice | BigDecimal | 总价 |
| status | status | Integer | 订单状态 (0=待支付, 1=已支付, 2=已取消, 3=已超时, 4=已退款) |
| payment_method | paymentMethod | String | 支付方式 (WECHAT, ALIPAY) |
| payment_time | paymentTime | LocalDateTime | 支付时间 ✅ |
| create_time | createTime | LocalDateTime | 创建时间 |

### 10. Post (社区动态)

| 数据库字段 | Java 属性 | 类型 | 说明 |
|-----------|----------|------|------|
| id | id | Long | 动态ID |
| user_id | userId | Long | 发布用户ID |
| conference_id | conferenceId | Long | 所属大会ID |
| content | content | String | 动态内容 |
| images | images | String | 图片URL(逗号分隔) |
| topic_id | topicId | Long | 关联话题ID |
| original_post_id | originalPostId | Long | 原帖ID(转发时) |
| is_repost | isRepost | Integer | 是否为转发(0=否, 1=是) ✅ |
| ref_type | refType | String | 引用类型(LIVE=直播, ACTIVITY=活动) ✅ |
| ref_id | refId | Long | 引用对象ID ✅ |
| like_count | likeCount | Integer | 点赞数 |
| comment_count | commentCount | Integer | 评论数 |
| repost_count | repostCount | Integer | 转发数 |
| create_time | createTime | LocalDateTime | 发布时间 |

---

## 常见问题

### Q1: 前端日期字段显示不正确？
**A**: 后端使用以下日期格式:
- `LocalDate`: `yyyy-MM-dd` (如: 2025-04-15)
- `LocalTime`: `HH:mm:ss` (如: 09:00:00)
- `LocalDateTime`: `yyyy-MM-dd HH:mm:ss` (如: 2025-04-15 09:00:00)

### Q2: 下划线命名和驼峰命名如何对应？
**A**: MyBatis-Plus 已配置自动转换:
- 数据库: `snake_case` (如: `conference_id`)
- Java: `camelCase` (如: `conferenceId`)

### Q3: 如何区分白皮书、产品、书籍？
**A**: 使用 `materials` 表的 `file_type` 字段:
- `/api/achievements/papers` → `file_type = 'WHITEPAPER'`
- `/api/achievements/products` → `file_type = 'PRODUCT'`
- `/api/achievements/books` → `file_type = 'BOOK'`

### Q4: 某些接口返回空数组？
**A**: 说明数据库中该类型数据为空,需要插入测试数据。

### Q5: 议程详情如何包含嘉宾信息？
**A**: 使用 `GET /api/agenda/{id}`,返回的 VO 对象已包含嘉宾列表:
```json
{
  "items": [
    {
      "subject": "演讲主题",
      "guests": [{"name": "李明", "avatarUrl": "..."}]
    }
  ]
}
```

---

---

## MinIO对象存储说明

### 存储结构
```
xihu-conference/              # 存储桶名称
├── activities/               # 活动相关文件
├── community/                # 社区内容
├── conference/
│   ├── images/              # 会议图片
│   └── videos/              # 会议视频
├── exhibitors/
│   ├── images/
│   │   ├── intro/           # 展商简介图片
│   │   └── logo/            # 展商Logo
│   └── videos/              # 展商视频
├── guests/                   # 嘉宾相关
├── materials/
│   ├── images/              # 资料图片
│   └── pdf/                 # PDF文档
├── news/
│   ├── articles/            # 新闻文章
│   ├── images/              # 新闻图片
│   └── videos/              # 新闻视频
├── prizes/                   # 奖品相关
├── products/                 # 产品相关
├── replays/ 🆕              # **直播相关**
│   ├── images/              # 直播封面图片
│   └── videos/              # 直播录制视频
├── users/
│   ├── avatars/             # 用户头像
│   └── faces/               # 人脸识别
└── venues/                   # 场馆图片
```

### URL格式
- API地址: `http://localhost:9000`
- 控制台地址: `http://localhost:9001`
- 文件URL示例: `http://localhost:9000/xihu-conference/images/uuid-xxx.jpg`

### 文件类型与存储目录映射

| 业务场景 | 文件类型 | 存储目录 | 上传接口 |
|---------|---------|---------|---------|
| 大会图片 | 图片 | conference/images/ | POST /api/upload/image |
| 大会视频 | 视频 | conference/videos/ | POST /api/upload/video |
| 资料封面 | 图片 | materials/images/ | POST /api/upload/image |
| 资料文件 | PDF/PPT | materials/pdf/ | POST /api/upload/file |
| 嘉宾相关 | 图片 | guests/ | POST /api/upload/image |
| 用户头像 | 图片 | users/avatars/ | POST /api/upload/image |
| 人脸识别 | 图片 | users/faces/ | POST /api/upload/image |
| 新闻图片 | 图片 | news/images/ | POST /api/upload/image |
| 新闻视频 | 视频 | news/videos/ | POST /api/upload/video |
| 活动相关 | 图片 | activities/ | POST /api/upload/image |
| 展商Logo | 图片 | exhibitors/images/logo/ | POST /api/upload/image |
| 展商简介 | 图片 | exhibitors/images/intro/ | POST /api/upload/image |
| 展商视频 | 视频 | exhibitors/videos/ | POST /api/upload/video |
| **直播封面** 🆕 | 图片 | **replays/images/** | **POST /api/live/upload-cover** |
| **直播录制** 🆕 | 视频 | **replays/videos/** | 自动上传（结束直播后） |
| 场馆图片 | 图片 | venues/ | POST /api/upload/image |
| 社区内容 | 图片 | community/ | POST /api/upload/image |

### 文件大小限制
- 图片: 最大 5MB
- 视频: 最大 100MB
- 其他文件: 最大 50MB

### URL有效期
- 默认: 7天（可在MinioService中修改）
- 永久访问: 在MinIO控制台设置存储桶为公开访问

---

## 版本历史

| 版本 | 日期 | 说明 |
|------|------|------|
| v1.0 | 2025-11-26 | 初始版本,包含26张表完整API |
| v1.1 | 2025-11-27 | 新增字段更新:<br>- Conference表: posterUrl, promoVideoUrl<br>- Material表: coverImg<br>- User表: password, status<br>新增文件上传API |
| v1.2 | 2025-11-28 | 新增完整的积分抽奖系统:<br>- 第16章: 积分管理API (4个接口)<br>- 第17章: 抽奖管理API (4个接口)<br>- 支付宝沙箱支付集成<br>- 活动/直播转发和海报生成功能 |
| v1.3 | 2025-11-30 | 新增打卡和订单管理功能:<br>- 第19章: 打卡功能API (3个接口)<br>  · 拍照打卡(50积分奖励)<br>  · 直播转发打卡(20积分奖励)<br>  · 今日打卡状态查询<br>- 第20章: 订单管理补充API (3个接口)<br>  · 用户取消订单<br>  · 支付宝退款<br>  · 订单超时自动取消(定时任务)<br>- 订单状态新增: 3=已超时, 4=已退款<br>- 第8章: 活动报名渠道溯源功能<br>  · 报名接口支持sourceType和referralCode<br>  · 新增渠道统计接口(8.12)<br>  · 支持WEB/MP/QR/PROMO/OFFLINE五种渠道 |
| v1.4 | 2025-12-07 | **完整的直播功能集成** 🆕:<br>- 第12章: 直播管理API 重构 (11个接口)<br>  · 上传直播封面<br>  · 创建/开始/结束直播流<br>  · 直播列表和详情查询<br>  · 点赞、转发、海报生成<br>  · WebSocket 实时互动（聊天、点赞）<br>- 技术栈:<br>  · SRS 5.0.213 流媒体服务器<br>  · MinIO 统一存储管理<br>  · WebSocket (SockJS + STOMP)<br>- 新增表: live_replays (直播回放表)<br>- MinIO 目录结构规范化:<br>  · 直播封面: replays/images/<br>  · 直播录制: replays/videos/<br>  · 通用图片: news/images/<br>  · 通用视频: news/videos/<br>  · 资料文件: materials/pdf/<br>- 文件上传优化:<br>  · 支持保留原始文件名<br>  · 路径使用 MinioPathConfig 统一管理 |

---

**技术支持**: 西湖论剑大会技术团队  
**最后更新**: 2025年12月7日
