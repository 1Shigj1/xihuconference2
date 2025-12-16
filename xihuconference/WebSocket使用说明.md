# WebSocket 实时互动使用说明

## 后端配置

### 依赖
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-websocket</artifactId>
</dependency>
```

### WebSocket 端点
- **连接地址**: `ws://localhost:8088/ws-live`
- **支持 SockJS**: 是

## 功能列表

### 1. 实时聊天 (CHAT)
**发送地址**: `/app/live.chat/{liveId}`  
**订阅地址**: `/topic/live/{liveId}`

**前端发送消息格式**:
```json
{
  "type": "CHAT",
  "liveId": 1,
  "userId": 123,
  "userName": "张三",
  "content": "这个会议很精彩！",
  "timestamp": 1700000000000
}
```

**后端广播消息格式**:
```json
{
  "type": "CHAT",
  "liveId": 1,
  "userId": 123,
  "userName": "张三",
  "content": "这个会议很精彩！",
  "timestamp": 1700000000123
}
```

**数据持久化**: 聊天消息会保存到 `comments` 表
- `target_type` = `"LIVE"`
- `target_id` = `直播ID`
- `content` = `聊天内容`
- `user_id` = `用户ID`

---

### 2. 实时点赞 (LIKE)
**发送地址**: `/app/live.like/{liveId}`  
**订阅地址**: `/topic/live/{liveId}`

**前端发送消息格式**:
```json
{
  "type": "LIKE",
  "liveId": 1,
  "userId": 123,
  "count": 1
}
```

**后端广播消息格式**:
```json
{
  "type": "LIKE",
  "liveId": 1,
  "userId": 123,
  "count": 1,
  "likeCount": 12345,  // 数据库中的最新总点赞数
  "timestamp": 1700000000456
}
```

**数据持久化**: 点赞数会实时更新到 `live_replays` 表的 `like_count` 字段

---

### 3. 用户加入 (JOIN)
**发送地址**: `/app/live.join/{liveId}`  
**订阅地址**: `/topic/live/{liveId}`

**前端发送消息格式**:
```json
{
  "type": "JOIN",
  "liveId": 1,
  "userId": 123,
  "userName": "李四"
}
```

**后端广播消息格式**:
```json
{
  "type": "JOIN",
  "liveId": 1,
  "userId": 123,
  "userName": "李四",
  "timestamp": 1700000000789
}
```

**数据持久化**: 用户加入时会增加 `live_replays` 表的 `view_count` 字段

---

## 前端集成示例 (Vue3 + SockJS + Stomp)

### 安装依赖
```bash
npm install sockjs-client @stomp/stompjs
```

### 使用示例
```vue
<template>
  <div class="live-room">
    <!-- 聊天区域 -->
    <div class="chat-messages">
      <div v-for="msg in chatMessages" :key="msg.timestamp" class="message">
        <span class="user-name">{{ msg.userName }}:</span>
        <span class="content">{{ msg.content }}</span>
      </div>
    </div>
    
    <!-- 输入框 -->
    <div class="input-area">
      <input v-model="inputText" @keyup.enter="sendMessage" placeholder="说点什么...">
      <button @click="sendMessage">发送</button>
      <button @click="sendLike">👍 点赞 ({{ likeCount }})</button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import SockJS from 'sockjs-client'
import { Client } from '@stomp/stompjs'

const liveId = ref(1) // 当前直播ID
const userId = ref(123) // 当前用户ID
const userName = ref('游客') // 当前用户名

const chatMessages = ref([])
const likeCount = ref(0)
const inputText = ref('')

let stompClient = null

// 连接 WebSocket
const connect = () => {
  const socket = new SockJS('http://localhost:8088/ws-live')
  
  stompClient = new Client({
    webSocketFactory: () => socket,
    reconnectDelay: 5000, // 自动重连
    heartbeatIncoming: 4000,
    heartbeatOutgoing: 4000,
    
    onConnect: () => {
      console.log('WebSocket 连接成功')
      
      // 订阅直播间消息
      stompClient.subscribe(`/topic/live/${liveId.value}`, (message) => {
        const data = JSON.parse(message.body)
        handleMessage(data)
      })
      
      // 发送加入消息
      sendJoinMessage()
    },
    
    onStompError: (frame) => {
      console.error('WebSocket 错误:', frame)
    }
  })
  
  stompClient.activate()
}

// 处理接收到的消息
const handleMessage = (data) => {
  console.log('收到消息:', data)
  
  switch(data.type) {
    case 'CHAT':
      chatMessages.value.push(data)
      break
      
    case 'LIKE':
      likeCount.value = data.likeCount // 更新为数据库最新值
      break
      
    case 'JOIN':
      chatMessages.value.push({
        type: 'SYSTEM',
        content: `${data.userName} 加入了直播间`,
        timestamp: data.timestamp
      })
      break
  }
}

// 发送聊天消息
const sendMessage = () => {
  if (!inputText.value.trim()) return
  
  const message = {
    type: 'CHAT',
    liveId: liveId.value,
    userId: userId.value,
    userName: userName.value,
    content: inputText.value,
    timestamp: Date.now()
  }
  
  stompClient.publish({
    destination: `/app/live.chat/${liveId.value}`,
    body: JSON.stringify(message)
  })
  
  inputText.value = ''
}

// 发送点赞
const sendLike = () => {
  const message = {
    type: 'LIKE',
    liveId: liveId.value,
    userId: userId.value,
    count: 1
  }
  
  stompClient.publish({
    destination: `/app/live.like/${liveId.value}`,
    body: JSON.stringify(message)
  })
}

// 发送加入消息
const sendJoinMessage = () => {
  const message = {
    type: 'JOIN',
    liveId: liveId.value,
    userId: userId.value,
    userName: userName.value
  }
  
  stompClient.publish({
    destination: `/app/live.join/${liveId.value}`,
    body: JSON.stringify(message)
  })
}

// 断开连接
const disconnect = () => {
  if (stompClient) {
    stompClient.deactivate()
  }
}

onMounted(() => {
  connect()
})

onUnmounted(() => {
  disconnect()
})
</script>
```

---

## 测试步骤

### 1. 启动后端
```bash
cd xihuconference
mvn spring-boot:run
```

### 2. 测试工具推荐
- **浏览器扩展**: WebSocket King Client
- **在线工具**: https://websocket.org/echo.html

### 3. 测试连接
**连接地址**: `ws://localhost:8088/ws-live`

### 4. 发送测试消息
```json
// 连接后先 CONNECT
CONNECT
accept-version:1.0,1.1,2.0

// 订阅
SUBSCRIBE
id:sub-0
destination:/topic/live/1

// 发送聊天
SEND
destination:/app/live.chat/1
content-type:application/json

{"type":"CHAT","liveId":1,"userId":123,"userName":"测试用户","content":"Hello!"}

// 发送点赞
SEND
destination:/app/live.like/1
content-type:application/json

{"type":"LIKE","liveId":1,"userId":123,"count":1}
```

---

## 数据库字段说明

### live_replays 表
| 字段名 | 类型 | 说明 | 是否更新 |
|--------|------|------|---------|
| view_count | int(11) | 观看数 | ✅ 用户JOIN时+1 |
| like_count | int(11) | 点赞数 | ✅ 用户LIKE时+1 |

### comments 表（统一评论表）
| 字段名 | 类型 | 说明 | WebSocket触发 |
|--------|------|------|--------------|
| id | bigint(20) | 评论ID | 自动生成 |
| user_id | bigint(20) | 用户ID | ✅ 来自消息 |
| target_type | varchar(20) | 目标类型 | ✅ LIVE |
| target_id | bigint(20) | 直播ID | ✅ 来自路径 |
| content | varchar(1000) | 聊天内容 | ✅ 来自消息 |
| parent_id | bigint(20) | 父评论ID | ❌ NULL |
| create_time | datetime | 创建时间 | 自动填充 |

---

## REST API 接口

### 1. 获取直播间聊天记录
```http
GET /api/comments/live/{liveId}?pageNum=1&pageSize=50
```

**响应示例**:
```json
{
  "code": 200,
  "msg": "success",
  "data": [
    {
      "id": 1,
      "userId": 123,
      "targetType": "LIVE",
      "targetId": 1,
      "content": "这个会议很精彩！",
      "parentId": null,
      "createTime": "2025-11-27T10:30:00"
    }
  ]
}
```

### 2. 统计评论数量
```http
GET /api/comments/count?targetType=LIVE&targetId=1
```

### 3. 获取评论列表
```http
GET /api/comments/list?targetType=LIVE&targetId=1
```

### 4. 发表评论（REST方式）
```http
POST /api/comments/add
Content-Type: application/json

{
  "userId": 123,
  "targetType": "LIVE",
  "targetId": 1,
  "content": "这是一条评论"
}
```

### 5. 删除评论
```http
DELETE /api/comments/{id}
```

---

## 注意事项

1. **跨域配置**: WebSocket 已配置 `setAllowedOriginPatterns("*")`
2. **消息持久化**: 
   - ✅ **点赞消息**: 实时更新到 `live_replays.like_count` 字段
   - ✅ **聊天消息**: 保存到 `comments` 表（`target_type='LIVE'`）
   - ✅ **用户加入**: 增加 `live_replays.view_count` 字段
3. **错误处理**: 数据库更新失败不会影响 WebSocket 实时广播
4. **性能优化**: 
   - 高并发场景建议使用 Redis 缓存点赞数，定期批量写入数据库
   - 聊天记录可设置定期归档，避免单表数据过大
5. **安全建议**: 
   - 生产环境需添加用户身份验证
   - 消息内容过滤（敏感词、XSS 防护）
   - 限流控制（防止刷屏）
6. **历史消息加载**: 
   - 用户进入直播间时，先通过 REST API (`/api/comments/live/{liveId}`) 加载历史聊天记录
   - 然后订阅 WebSocket 接收实时消息

---

## API 兼容性

### REST API 查询点赞数
```bash
GET /api/live/1
```

**响应包含 likeCount 字段**:
```json
{
  "code": 200,
  "msg": "success",
  "data": {
    "id": 1,
    "title": "开幕式直播",
    "viewCount": 1234,
    "likeCount": 5678,  // 点赞总数
    ...
  }
}
```
