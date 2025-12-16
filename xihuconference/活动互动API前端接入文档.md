# 活动互动 API 前端接入文档

**版本**: v1.0  
**更新时间**: 2025-12-08  
**后端服务**: http://localhost:8088

---

## 📋 目录

1. [功能概述](#功能概述)
2. [接口清单](#接口清单)
3. [详细接口文档](#详细接口文档)
4. [前端集成指南](#前端集成指南)
5. [数据字段说明](#数据字段说明)

---

## 功能概述

活动互动系统提供完整的用户互动功能，包括：
- **浏览统计**: 记录用户浏览活动的行为
- **点赞功能**: 支持点赞/取消点赞
- **收藏功能**: 支持收藏/取消收藏
- **评论功能**: 发表评论和查看评论列表
- **分享功能**: 转发活动到社区、生成海报
- **报名渠道**: 展示不同渠道的报名人数统计
- **综合统计**: 获取活动的所有互动数据

---

## 接口清单

| 功能 | 接口 | 方法 | 说明 |
|------|------|------|------|
| 记录浏览 | /api/activity/view | POST | 打开详情页时调用 |
| 点赞/取消点赞 | /api/activity/like | POST | 切换点赞状态 |
| 收藏/取消收藏 | /api/activity/favorite | POST | 切换收藏状态，返回状态 |
| 发表评论 | /api/activity/comment | POST | 提交评论内容 |
| 获取评论列表 | /api/activity/{id}/comments | GET | 获取所有评论 |
| 转发到社区 | /api/activity/share | POST | 创建转发帖子 |
| 生成海报 | /api/activity/poster | POST | 生成分享海报 |
| 获取活动状态 | /api/activity/{id}/status | GET | 查询是否已报名/点赞 |
| 报名渠道统计 | /api/activity/{id}/channel-statistics | GET | 各渠道报名人数 |
| 综合统计 | /api/activity/{id}/statistics | GET | 所有互动数据 |

---

## 详细接口文档

### 1. 记录活动浏览 👁️

**接口**: `POST /api/activity/view`

**请求参数**:
```json
{
  "userId": 1,           // 用户ID，可为null（游客浏览）
  "activityId": 100      // 活动ID，必填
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

**前端调用时机**:
```javascript
// 在活动详情页加载时自动调用
onMounted(() => {
  // 记录浏览
  axios.post('/api/activity/view', {
    userId: getUserId(),      // 如果未登录可传null
    activityId: route.params.id
  });
});
```

---

### 2. 点赞/取消点赞活动 ❤️

**接口**: `POST /api/activity/like`

**请求参数**:
```json
{
  "userId": 1,           // 用户ID，必填
  "targetId": 100        // 活动ID，必填
}
```

**响应示例**:
```json
{
  "code": 200,
  "message": "点赞成功",    // 或 "取消点赞成功"
  "data": null
}
```

**业务逻辑**:
- 如果用户已点赞，则取消点赞
- 如果用户未点赞，则添加点赞
- 需要登录才能点赞

**前端实现**:
```javascript
const handleLike = async () => {
  try {
    const res = await axios.post('/api/activity/like', {
      userId: currentUserId.value,
      targetId: activityId.value
    });
    
    if (res.data.code === 200) {
      // 切换点赞状态
      isLiked.value = !isLiked.value;
      // 更新点赞数
      if (isLiked.value) {
        likeCount.value++;
      } else {
        likeCount.value--;
      }
    }
  } catch (error) {
    console.error('点赞失败:', error);
  }
};
```

---

### 3. 收藏/取消收藏活动 ⭐

**接口**: `POST /api/activity/favorite`

**请求参数**:
```json
{
  "userId": 1,           // 用户ID，必填
  "activityId": 100      // 活动ID，必填
}
```

**响应示例**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "isFavorited": true,      // true=已收藏, false=已取消
    "favoriteCount": 10       // 当前总收藏数
  }
}
```

**业务逻辑**:
- 自动切换收藏状态
- 返回当前状态和总收藏数
- 需要登录才能收藏

**前端实现**:
```javascript
const handleFavorite = async () => {
  try {
    const res = await axios.post('/api/activity/favorite', {
      userId: currentUserId.value,
      activityId: activityId.value
    });
    
    if (res.data.code === 200) {
      // 更新收藏状态
      isFavorited.value = res.data.data.isFavorited;
      favoriteCount.value = res.data.data.favoriteCount;
      
      // 提示用户
      if (isFavorited.value) {
        message.success('收藏成功');
      } else {
        message.success('已取消收藏');
      }
    }
  } catch (error) {
    console.error('收藏失败:', error);
  }
};
```

---

### 4. 发表评论 💬

**接口**: `POST /api/activity/comment`

**请求参数**:
```json
{
  "userId": 1,           // 用户ID，必填
  "targetId": 100,       // 活动ID，必填
  "content": "这个活动很不错！", // 评论内容，必填
  "parentId": null       // 父评论ID，可选（用于回复）
}
```

**响应示例**:
```json
{
  "code": 200,
  "message": "评论成功",
  "data": null
}
```

**前端实现**:
```javascript
const submitComment = async () => {
  if (!commentContent.value.trim()) {
    message.warning('请输入评论内容');
    return;
  }
  
  try {
    const res = await axios.post('/api/activity/comment', {
      userId: currentUserId.value,
      targetId: activityId.value,
      content: commentContent.value,
      parentId: replyToCommentId.value || null
    });
    
    if (res.data.code === 200) {
      message.success('评论成功');
      commentContent.value = '';
      // 刷新评论列表
      loadComments();
    }
  } catch (error) {
    console.error('评论失败:', error);
  }
};
```

---

### 5. 获取评论列表 📝

**接口**: `GET /api/activity/{id}/comments`

**请求参数**: 无（活动ID在路径中）

**响应示例**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": [
    {
      "id": 1,
      "userId": 10,
      "targetType": "ACTIVITY",
      "targetId": 100,
      "content": "这个活动很不错！",
      "parentId": null,
      "createTime": "2025-12-08 10:30:00"
    },
    {
      "id": 2,
      "userId": 20,
      "targetType": "ACTIVITY",
      "targetId": 100,
      "content": "我也觉得",
      "parentId": 1,
      "createTime": "2025-12-08 11:15:00"
    }
  ]
}
```

**前端实现**:
```javascript
const loadComments = async () => {
  try {
    const res = await axios.get(`/api/activity/${activityId.value}/comments`);
    if (res.data.code === 200) {
      comments.value = res.data.data;
    }
  } catch (error) {
    console.error('加载评论失败:', error);
  }
};
```

---

### 6. 获取活动状态 ℹ️

**接口**: `GET /api/activity/{id}/status?userId=1`

**请求参数**:
- `id`: 活动ID（路径参数）
- `userId`: 用户ID（查询参数）

**响应示例**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "hasJoined": true,      // 是否已报名
    "hasLiked": false,      // 是否已点赞
    "likeCount": 25,        // 点赞数
    "commentCount": 10      // 评论数
  }
}
```

**前端调用时机**:
```javascript
// 在活动详情页加载时获取用户状态
onMounted(async () => {
  try {
    const res = await axios.get(`/api/activity/${activityId.value}/status`, {
      params: { userId: currentUserId.value }
    });
    
    if (res.data.code === 200) {
      isJoined.value = res.data.data.hasJoined;
      isLiked.value = res.data.data.hasLiked;
      likeCount.value = res.data.data.likeCount;
      commentCount.value = res.data.data.commentCount;
    }
  } catch (error) {
    console.error('获取状态失败:', error);
  }
});
```

---

### 7. 报名渠道统计 📊

**接口**: `GET /api/activity/{id}/channel-statistics`

**请求参数**: 无（活动ID在路径中）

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
      "percentage": 50.00
    },
    {
      "channelType": "MP",
      "channelName": "小程序",
      "count": 80,
      "percentage": 26.67
    },
    {
      "channelType": "QR",
      "channelName": "扫码报名",
      "count": 40,
      "percentage": 13.33
    },
    {
      "channelType": "PROMO",
      "channelName": "推广链接",
      "count": 20,
      "percentage": 6.67
    },
    {
      "channelType": "OFFLINE",
      "channelName": "线下报名",
      "count": 10,
      "percentage": 3.33
    }
  ]
}
```

**渠道类型说明**:
- `WEB`: 官网报名
- `MP`: 小程序报名
- `QR`: 扫码报名
- `PROMO`: 推广链接
- `OFFLINE`: 线下报名

**前端展示示例**:
```vue
<template>
  <div class="channel-statistics">
    <h3>报名渠道统计</h3>
    <div v-for="channel in channelStats" :key="channel.channelType" class="channel-item">
      <div class="channel-info">
        <span class="channel-name">{{ channel.channelName }}</span>
        <span class="channel-count">{{ channel.count }}人</span>
      </div>
      <div class="progress-bar">
        <div class="progress" :style="{ width: channel.percentage + '%' }"></div>
      </div>
      <span class="percentage">{{ channel.percentage }}%</span>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import axios from 'axios';

const channelStats = ref([]);

onMounted(async () => {
  const res = await axios.get(`/api/activity/${activityId.value}/channel-statistics`);
  if (res.data.code === 200) {
    channelStats.value = res.data.data;
  }
});
</script>
```

---

### 8. 综合统计数据 📈

**接口**: `GET /api/activity/{id}/statistics`

**请求参数**: 无（活动ID在路径中）

**响应示例**:
```json
{
  "code": 200,
  "message": "查询成功",
  "data": {
    "activityId": 100,
    "viewCount": 1500,           // 浏览量 🆕
    "participantCount": 300,     // 报名人数
    "likeCount": 120,            // 点赞数
    "shareCount": 45,            // 分享次数 🆕
    "commentCount": 80,          // 评论数
    "favoriteCount": 90,         // 收藏次数 🆕
    "status": 1,                 // 活动状态 0=报名中 1=进行中 2=已结束
    "isPaid": false,             // 是否付费
    "price": 0.00,               // 价格
    "maxParticipants": 500,      // 最大名额
    "remainingQuota": 200,       // 剩余名额
    "registrationRate": 60.00    // 报名率(%)
  }
}
```

**前端展示示例**:
```vue
<template>
  <div class="activity-statistics">
    <div class="stat-card">
      <div class="stat-icon">👁️</div>
      <div class="stat-value">{{ stats.viewCount }}</div>
      <div class="stat-label">浏览量</div>
    </div>
    
    <div class="stat-card">
      <div class="stat-icon">❤️</div>
      <div class="stat-value">{{ stats.likeCount }}</div>
      <div class="stat-label">点赞数</div>
    </div>
    
    <div class="stat-card">
      <div class="stat-icon">⭐</div>
      <div class="stat-value">{{ stats.favoriteCount }}</div>
      <div class="stat-label">收藏数</div>
    </div>
    
    <div class="stat-card">
      <div class="stat-icon">💬</div>
      <div class="stat-value">{{ stats.commentCount }}</div>
      <div class="stat-label">评论数</div>
    </div>
    
    <div class="stat-card">
      <div class="stat-icon">🔗</div>
      <div class="stat-value">{{ stats.shareCount }}</div>
      <div class="stat-label">分享数</div>
    </div>
    
    <div class="stat-card">
      <div class="stat-icon">👥</div>
      <div class="stat-value">{{ stats.participantCount }}</div>
      <div class="stat-label">报名人数</div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import axios from 'axios';

const stats = ref({});

const loadStatistics = async () => {
  try {
    const res = await axios.get(`/api/activity/${activityId.value}/statistics`);
    if (res.data.code === 200) {
      stats.value = res.data.data;
    }
  } catch (error) {
    console.error('加载统计数据失败:', error);
  }
};

onMounted(() => {
  loadStatistics();
});
</script>

<style scoped>
.activity-statistics {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 16px;
  padding: 20px;
}

.stat-card {
  background: #fff;
  border-radius: 8px;
  padding: 20px;
  text-align: center;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}

.stat-icon {
  font-size: 32px;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  color: #333;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 14px;
  color: #666;
}
</style>
```

---

### 9. 转发到社区 🔗

**接口**: `POST /api/activity/share`

**请求参数**:
```json
{
  "userId": 1,              // 用户ID，必填
  "targetId": 100,          // 活动ID，必填
  "conferenceId": 1,        // 大会ID，可选
  "topicId": 2,             // 话题ID，可选
  "content": "推荐这个活动！" // 转发语，可选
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

---

### 10. 生成活动海报 🖼️

**接口**: `POST /api/activity/poster`

**请求参数**:
```json
{
  "targetId": 100,    // 活动ID，必填
  "userId": 1         // 用户ID，可选
}
```

**响应示例**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": "http://localhost:9000/xihuconference/posters/activity_100_1733648400000.png"
}
```

---

## 前端集成指南

### 完整的活动详情页实现

```vue
<template>
  <div class="activity-detail">
    <!-- 活动基本信息 -->
    <div class="activity-header">
      <img :src="activity.coverImg" class="cover-image" />
      <h1>{{ activity.title }}</h1>
      <p class="description">{{ activity.description }}</p>
    </div>
    
    <!-- 互动操作栏 -->
    <div class="action-bar">
      <button @click="handleLike" :class="{ active: isLiked }">
        ❤️ {{ likeCount }}
      </button>
      
      <button @click="handleFavorite" :class="{ active: isFavorited }">
        ⭐ {{ favoriteCount }}
      </button>
      
      <button @click="showComments = !showComments">
        💬 {{ commentCount }}
      </button>
      
      <button @click="handleShare">
        🔗 分享
      </button>
    </div>
    
    <!-- 统计数据 -->
    <div class="statistics">
      <div class="stat-item">
        <span class="label">浏览量</span>
        <span class="value">{{ statistics.viewCount }}</span>
      </div>
      <div class="stat-item">
        <span class="label">报名人数</span>
        <span class="value">{{ statistics.participantCount }}</span>
      </div>
      <div class="stat-item">
        <span class="label">剩余名额</span>
        <span class="value">{{ statistics.remainingQuota }}</span>
      </div>
    </div>
    
    <!-- 报名渠道统计 -->
    <div class="channel-statistics">
      <h3>报名渠道分布</h3>
      <div v-for="channel in channelStats" :key="channel.channelType" class="channel-item">
        <span class="channel-name">{{ channel.channelName }}</span>
        <div class="progress-bar">
          <div class="progress" :style="{ width: channel.percentage + '%' }"></div>
        </div>
        <span class="channel-data">{{ channel.count }}人 ({{ channel.percentage }}%)</span>
      </div>
    </div>
    
    <!-- 评论区 -->
    <div v-if="showComments" class="comments-section">
      <h3>评论列表</h3>
      
      <!-- 发表评论 -->
      <div class="comment-input">
        <textarea v-model="commentContent" placeholder="说点什么..."></textarea>
        <button @click="submitComment">发表</button>
      </div>
      
      <!-- 评论列表 -->
      <div class="comment-list">
        <div v-for="comment in comments" :key="comment.id" class="comment-item">
          <div class="comment-user">用户{{ comment.userId }}</div>
          <div class="comment-content">{{ comment.content }}</div>
          <div class="comment-time">{{ comment.createTime }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue';
import { useRoute } from 'vue-router';
import axios from 'axios';
import { message } from 'ant-design-vue';

const route = useRoute();
const activityId = ref(route.params.id);
const currentUserId = ref(1); // 从登录状态获取

// 活动数据
const activity = ref({});
const statistics = ref({});
const channelStats = ref([]);

// 用户状态
const isLiked = ref(false);
const isFavorited = ref(false);
const isJoined = ref(false);

// 互动数据
const likeCount = ref(0);
const favoriteCount = ref(0);
const commentCount = ref(0);

// 评论相关
const showComments = ref(false);
const comments = ref([]);
const commentContent = ref('');

// 加载活动信息
const loadActivity = async () => {
  try {
    const res = await axios.get(`/api/activity/${activityId.value}`);
    if (res.data.code === 200) {
      activity.value = res.data.data;
    }
  } catch (error) {
    console.error('加载活动失败:', error);
  }
};

// 记录浏览
const recordView = async () => {
  try {
    await axios.post('/api/activity/view', {
      userId: currentUserId.value,
      activityId: activityId.value
    });
  } catch (error) {
    console.error('记录浏览失败:', error);
  }
};

// 加载用户状态
const loadStatus = async () => {
  try {
    const res = await axios.get(`/api/activity/${activityId.value}/status`, {
      params: { userId: currentUserId.value }
    });
    
    if (res.data.code === 200) {
      isJoined.value = res.data.data.hasJoined;
      isLiked.value = res.data.data.hasLiked;
      likeCount.value = res.data.data.likeCount;
      commentCount.value = res.data.data.commentCount;
    }
  } catch (error) {
    console.error('加载状态失败:', error);
  }
};

// 加载统计数据
const loadStatistics = async () => {
  try {
    const res = await axios.get(`/api/activity/${activityId.value}/statistics`);
    if (res.data.code === 200) {
      statistics.value = res.data.data;
    }
  } catch (error) {
    console.error('加载统计失败:', error);
  }
};

// 加载渠道统计
const loadChannelStats = async () => {
  try {
    const res = await axios.get(`/api/activity/${activityId.value}/channel-statistics`);
    if (res.data.code === 200) {
      channelStats.value = res.data.data;
    }
  } catch (error) {
    console.error('加载渠道统计失败:', error);
  }
};

// 加载评论
const loadComments = async () => {
  try {
    const res = await axios.get(`/api/activity/${activityId.value}/comments`);
    if (res.data.code === 200) {
      comments.value = res.data.data;
      commentCount.value = comments.value.length;
    }
  } catch (error) {
    console.error('加载评论失败:', error);
  }
};

// 点赞
const handleLike = async () => {
  try {
    const res = await axios.post('/api/activity/like', {
      userId: currentUserId.value,
      targetId: activityId.value
    });
    
    if (res.data.code === 200) {
      isLiked.value = !isLiked.value;
      if (isLiked.value) {
        likeCount.value++;
        message.success('点赞成功');
      } else {
        likeCount.value--;
        message.success('取消点赞');
      }
    }
  } catch (error) {
    message.error('操作失败');
  }
};

// 收藏
const handleFavorite = async () => {
  try {
    const res = await axios.post('/api/activity/favorite', {
      userId: currentUserId.value,
      activityId: activityId.value
    });
    
    if (res.data.code === 200) {
      isFavorited.value = res.data.data.isFavorited;
      favoriteCount.value = res.data.data.favoriteCount;
      
      if (isFavorited.value) {
        message.success('收藏成功');
      } else {
        message.success('取消收藏');
      }
    }
  } catch (error) {
    message.error('操作失败');
  }
};

// 发表评论
const submitComment = async () => {
  if (!commentContent.value.trim()) {
    message.warning('请输入评论内容');
    return;
  }
  
  try {
    const res = await axios.post('/api/activity/comment', {
      userId: currentUserId.value,
      targetId: activityId.value,
      content: commentContent.value
    });
    
    if (res.data.code === 200) {
      message.success('评论成功');
      commentContent.value = '';
      loadComments();
    }
  } catch (error) {
    message.error('评论失败');
  }
};

// 分享
const handleShare = async () => {
  // 可以打开分享弹窗，选择分享方式
  // 这里简单示例转发到社区
  try {
    const res = await axios.post('/api/activity/share', {
      userId: currentUserId.value,
      targetId: activityId.value,
      content: '推荐这个活动！'
    });
    
    if (res.data.code === 200) {
      message.success('分享成功');
    }
  } catch (error) {
    message.error('分享失败');
  }
};

// 页面加载
onMounted(() => {
  loadActivity();
  recordView();
  loadStatus();
  loadStatistics();
  loadChannelStats();
  loadComments();
});
</script>

<style scoped>
.activity-detail {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.activity-header {
  margin-bottom: 30px;
}

.cover-image {
  width: 100%;
  max-height: 400px;
  object-fit: cover;
  border-radius: 8px;
  margin-bottom: 20px;
}

.action-bar {
  display: flex;
  gap: 16px;
  margin-bottom: 30px;
}

.action-bar button {
  padding: 10px 20px;
  border: 1px solid #ddd;
  border-radius: 4px;
  background: #fff;
  cursor: pointer;
  transition: all 0.3s;
}

.action-bar button.active {
  background: #1890ff;
  color: #fff;
  border-color: #1890ff;
}

.statistics {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 16px;
  margin-bottom: 30px;
}

.stat-item {
  background: #f5f5f5;
  padding: 20px;
  border-radius: 8px;
  text-align: center;
}

.channel-statistics {
  background: #fff;
  padding: 20px;
  border-radius: 8px;
  margin-bottom: 30px;
}

.channel-item {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.channel-name {
  width: 100px;
  font-weight: 500;
}

.progress-bar {
  flex: 1;
  height: 20px;
  background: #f0f0f0;
  border-radius: 10px;
  overflow: hidden;
}

.progress {
  height: 100%;
  background: linear-gradient(90deg, #1890ff, #36cfc9);
  transition: width 0.3s;
}

.comments-section {
  background: #fff;
  padding: 20px;
  border-radius: 8px;
}

.comment-input {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
}

.comment-input textarea {
  flex: 1;
  padding: 10px;
  border: 1px solid #ddd;
  border-radius: 4px;
  resize: vertical;
  min-height: 80px;
}

.comment-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.comment-item {
  padding: 12px;
  background: #f5f5f5;
  border-radius: 4px;
}

.comment-user {
  font-weight: 500;
  margin-bottom: 8px;
}

.comment-time {
  font-size: 12px;
  color: #999;
  margin-top: 8px;
}
</style>
```

---

## 数据字段说明

### 活动状态 (status)
- `0`: 报名中
- `1`: 进行中
- `2`: 已结束

### 渠道类型 (channelType)
- `WEB`: 官网报名
- `MP`: 小程序报名
- `QR`: 扫码报名
- `PROMO`: 推广链接
- `OFFLINE`: 线下报名

### 互动类型 (actionType)
- `VIEW`: 浏览
- `LIKE`: 点赞
- `FAVORITE`: 收藏
- `SHARE`: 分享
- `DOWNLOAD`: 下载（用于资料下载）

### 目标类型 (targetType)
- `ACTIVITY`: 活动
- `POST`: 帖子
- `NEWS`: 新闻
- `MATERIAL`: 资料

---

## 注意事项

1. **登录校验**: 点赞、收藏、评论等操作需要用户登录
2. **浏览统计**: 浏览记录可以不登录，userId可传null
3. **状态同步**: 建议在操作后重新获取统计数据，保持数据一致性
4. **错误处理**: 所有接口调用都应添加 try-catch 错误处理
5. **加载优化**: 统计数据可以使用防抖/节流优化频繁请求
6. **缓存策略**: 渠道统计等不常变动的数据可以考虑前端缓存

---

## 测试清单

- [ ] 打开活动详情页自动记录浏览
- [ ] 点赞功能正常切换状态
- [ ] 收藏功能正常切换状态并返回正确数据
- [ ] 评论功能可以正常发表和显示
- [ ] 评论列表正确加载
- [ ] 转发功能正常创建帖子
- [ ] 海报生成功能正常返回图片URL
- [ ] 活动状态正确显示用户的互动状态
- [ ] 渠道统计数据正确展示各渠道报名情况
- [ ] 综合统计数据包含所有互动指标

---

**版本历史**:
- v1.0 (2025-12-08): 初始版本，包含所有活动互动接口文档
