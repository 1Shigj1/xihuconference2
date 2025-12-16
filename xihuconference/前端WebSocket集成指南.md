# 直播间实时推送 - 前端集成指南

## 📡 功能说明

用户在直播间发送**聊天、提问、签名**后，其他用户**无需刷新**即可实时看到新内容。

---

## 🔧 前端安装依赖

```bash
npm install sockjs-client @stomp/stompjs
```

---

## 📋 WebSocket 订阅地址

| 功能 | 订阅Topic | 触发时机 |
|------|----------|---------|
| **聊天消息** | `/topic/live/{liveId}/comment` | 用户发送评论 |
| **提问** | `/topic/live/{liveId}/question` | 用户提交提问 |
| **回答** | `/topic/live/{liveId}/answer` | 主持人回答问题 |
| **签名墙** | `/topic/live/{liveId}/signature` | 用户提交签名 |

---

## 💻 完整代码示例

### 1. 在 Live.vue 中添加 WebSocket 连接

```vue
<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import SockJS from 'sockjs-client'
import { Client } from '@stomp/stompjs'

const liveId = ref(null) // 从路由获取
const stompClient = ref(null)

// 聊天消息列表
const comments = ref([])
// 提问列表
const questions = ref([])
// 签名列表
const signatures = ref([])

// 连接 WebSocket
const connectWebSocket = () => {
  const socket = new SockJS('http://localhost:8088/ws-live')
  
  stompClient.value = new Client({
    webSocketFactory: () => socket,
    reconnectDelay: 5000, // 自动重连
    heartbeatIncoming: 4000,
    heartbeatOutgoing: 4000,
    
    onConnect: () => {
      console.log('✅ WebSocket 连接成功')
      
      // 订阅聊天消息
      stompClient.value.subscribe(`/topic/live/${liveId.value}/comment`, (message) => {
        const newComment = JSON.parse(message.body)
        console.log('📩 收到新评论:', newComment)
        comments.value.push(newComment)
      })
      
      // 订阅新提问
      stompClient.value.subscribe(`/topic/live/${liveId.value}/question`, (message) => {
        const newQuestion = JSON.parse(message.body)
        console.log('❓ 收到新提问:', newQuestion)
        questions.value.push(newQuestion)
      })
      
      // 订阅回答更新
      stompClient.value.subscribe(`/topic/live/${liveId.value}/answer`, (message) => {
        const updatedQuestion = JSON.parse(message.body)
        console.log('✅ 提问已回答:', updatedQuestion)
        
        // 更新本地问题列表
        const index = questions.value.findIndex(q => q.id === updatedQuestion.id)
        if (index !== -1) {
          questions.value[index] = updatedQuestion
        }
      })
      
      // 订阅新签名
      stompClient.value.subscribe(`/topic/live/${liveId.value}/signature`, (message) => {
        const newSignature = JSON.parse(message.body)
        console.log('✍️ 收到新签名:', newSignature)
        signatures.value.push(newSignature)
      })
    },
    
    onStompError: (frame) => {
      console.error('❌ WebSocket 错误:', frame)
    },
    
    onDisconnect: () => {
      console.log('🔌 WebSocket 已断开')
    }
  })
  
  stompClient.value.activate()
}

// 断开 WebSocket
const disconnectWebSocket = () => {
  if (stompClient.value) {
    stompClient.value.deactivate()
    console.log('🔌 主动断开 WebSocket')
  }
}

onMounted(() => {
  // 从路由获取 liveId
  liveId.value = route.params.id
  
  // 连接 WebSocket
  connectWebSocket()
  
  // 加载初始数据（历史记录）
  loadInitialData()
})

onUnmounted(() => {
  disconnectWebSocket()
})

// 加载初始数据（页面刷新时）
const loadInitialData = async () => {
  // 加载历史聊天记录
  const commentsRes = await getComments('LIVE', liveId.value)
  comments.value = commentsRes.data
  
  // 加载历史提问
  const questionsRes = await getQuestions(liveId.value)
  questions.value = questionsRes.data
  
  // 加载历史签名
  const signaturesRes = await getSignatures(liveId.value)
  signatures.value = signaturesRes.data
}
</script>
```

---

## 🎯 关键要点

### ✅ 优势

1. **实时性**：其他用户无需刷新，立即看到新内容
2. **低成本**：减少轮询，降低服务器压力
3. **用户体验**：直播间互动更流畅

### ⚠️ 注意事项

1. **进入页面时**：
   - ✅ 先通过 REST API 加载历史数据
   - ✅ 再连接 WebSocket 接收实时推送

2. **离开页面时**：
   - ✅ 必须断开 WebSocket 连接（`onUnmounted`）

3. **网络断开**：
   - ✅ Client 会自动重连（`reconnectDelay: 5000`）

---

## 📊 数据流程图

```
用户A 发送评论
    ↓
后端 POST /api/comments/add
    ↓
保存到数据库 + WebSocket 广播
    ↓
用户B/C/D 实时收到消息
    ↓
前端自动添加到聊天列表（无需刷新）
```

---

## 🔍 调试技巧

### 检查 WebSocket 连接

打开浏览器开发者工具：

1. **Network 标签** → **WS** → 查看 WebSocket 连接状态
2. **Console 标签** → 查看日志：
   - `✅ WebSocket 连接成功`
   - `📩 收到新评论: {...}`

### 测试实时推送

1. 打开两个浏览器窗口，都进入同一个直播间
2. 在窗口A发送评论
3. 窗口B应该立即显示新评论（无需刷新）

---

## 📝 完整API对照表

| 功能 | REST API（发送） | WebSocket Topic（接收） |
|------|----------------|----------------------|
| 聊天 | `POST /api/comments/add` | `/topic/live/{id}/comment` |
| 提问 | `POST /api/live/questions` | `/topic/live/{id}/question` |
| 回答 | `POST /api/live/questions/answer` | `/topic/live/{id}/answer` |
| 签名 | `POST /api/live/signatures` | `/topic/live/{id}/signature` |

---

## ❓ 关于提问点赞功能

**已取消**：提问不再支持点赞功能。

如果前端代码中有提问点赞按钮，请直接删除相关代码。

---

## 🚀 开始使用

1. ✅ 后端已完成 WebSocket 广播配置
2. ✅ 前端只需在 Live.vue 中添加上述代码
3. ✅ 重启前端，测试实时推送

**WebSocket 服务地址**：`http://localhost:8088/ws-live`
