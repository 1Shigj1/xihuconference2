# 活动名额 API 使用文档

## 概述

本文档描述了活动剩余名额查询相关的前端 API 接口。系统使用 **Redis 缓存 + 数据库计算** 的方式,提供高性能的名额查询服务。

---

## 接口列表

### 1. 获取单个活动剩余名额

**接口地址**: `GET /api/activity/{activityId}/quota`

**请求参数**:
- `activityId` (路径参数, Long, 必填): 活动ID

**响应示例**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "activityId": 1,
    "totalQuota": 100,
    "usedQuota": 35,
    "remainingQuota": 65,
    "usageRate": 35.0,
    "isFull": false
  }
}
```

**字段说明**:
| 字段 | 类型 | 说明 |
|------|------|------|
| activityId | Long | 活动ID |
| totalQuota | Integer | 活动总名额 |
| usedQuota | Integer | 已使用名额(已参与人数 + 待支付订单) |
| remainingQuota | Integer | 剩余名额 |
| usageRate | Double | 名额使用率(百分比,保留两位小数) |
| isFull | Boolean | 是否已满员 |

**前端调用示例** (Vue 3 + Axios):
```javascript
import request from '@/utils/request'

// 获取活动名额
export const getActivityQuota = (activityId) => {
  return request({
    url: `/api/activity/${activityId}/quota`,
    method: 'get'
  })
}

// 使用示例
async function loadQuota() {
  try {
    const res = await getActivityQuota(1)
    if (res.code === 200) {
      const quota = res.data
      console.log(`剩余名额: ${quota.remainingQuota}`)
      console.log(`是否满员: ${quota.isFull}`)
    }
  } catch (error) {
    console.error('获取名额失败', error)
  }
}
```

---

### 2. 批量获取多个活动剩余名额

**接口地址**: `POST /api/activity/quota/batch`

**请求参数**:
```json
[1, 2, 3, 4, 5]
```
- 请求体: Long 数组,包含多个活动ID

**响应示例**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": [
    {
      "activityId": 1,
      "totalQuota": 100,
      "usedQuota": 35,
      "remainingQuota": 65,
      "usageRate": 35.0,
      "isFull": false
    },
    {
      "activityId": 2,
      "totalQuota": 50,
      "usedQuota": 50,
      "remainingQuota": 0,
      "usageRate": 100.0,
      "isFull": true
    }
  ]
}
```

**前端调用示例** (Vue 3 + Axios):
```javascript
import request from '@/utils/request'

// 批量获取活动名额
export const batchGetActivityQuota = (activityIds) => {
  return request({
    url: '/api/activity/quota/batch',
    method: 'post',
    data: activityIds
  })
}

// 使用示例
async function loadBatchQuotas() {
  try {
    const activityIds = [1, 2, 3, 4, 5]
    const res = await batchGetActivityQuota(activityIds)
    if (res.code === 200) {
      const quotas = res.data
      
      // 创建一个 Map 方便查找
      const quotaMap = new Map(
        quotas.map(q => [q.activityId, q])
      )
      
      // 在活动列表中显示剩余名额
      activities.value = activities.value.map(activity => ({
        ...activity,
        quota: quotaMap.get(activity.id)
      }))
    }
  } catch (error) {
    console.error('批量获取名额失败', error)
  }
}
```

---

## 前端集成示例

### Vue 3 完整示例

```vue
<template>
  <div class="activity-list">
    <div v-for="activity in activities" :key="activity.id" class="activity-card">
      <h3>{{ activity.title }}</h3>
      
      <!-- 显示剩余名额 -->
      <div v-if="activity.quota" class="quota-info">
        <div v-if="activity.quota.isFull" class="quota-full">
          <el-tag type="danger">名额已满</el-tag>
        </div>
        <div v-else class="quota-available">
          <el-tag type="success">剩余 {{ activity.quota.remainingQuota }} 个名额</el-tag>
          <el-progress 
            :percentage="activity.quota.usageRate" 
            :color="getProgressColor(activity.quota.usageRate)"
          />
        </div>
      </div>
      
      <!-- 报名按钮 -->
      <el-button 
        type="primary" 
        :disabled="activity.quota?.isFull"
        @click="joinActivity(activity.id)"
      >
        {{ activity.quota?.isFull ? '名额已满' : '立即报名' }}
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getActivityList } from '@/api/activity'
import { batchGetActivityQuota } from '@/api/quota'

const activities = ref([])

// 加载活动列表
const loadActivities = async () => {
  try {
    const res = await getActivityList()
    if (res.code === 200) {
      activities.value = res.data.records
      
      // 批量加载名额信息
      const activityIds = activities.value.map(a => a.id)
      await loadQuotas(activityIds)
    }
  } catch (error) {
    console.error('加载活动失败', error)
  }
}

// 加载名额信息
const loadQuotas = async (activityIds) => {
  try {
    const res = await batchGetActivityQuota(activityIds)
    if (res.code === 200) {
      const quotaMap = new Map(res.data.map(q => [q.activityId, q]))
      
      activities.value = activities.value.map(activity => ({
        ...activity,
        quota: quotaMap.get(activity.id)
      }))
    }
  } catch (error) {
    console.error('加载名额失败', error)
  }
}

// 根据使用率返回进度条颜色
const getProgressColor = (rate) => {
  if (rate >= 90) return '#F56C6C'  // 红色
  if (rate >= 70) return '#E6A23C'  // 橙色
  return '#67C23A'                   // 绿色
}

// 报名活动
const joinActivity = async (activityId) => {
  // ... 报名逻辑
  
  // 报名成功后刷新名额
  await loadQuotas([activityId])
}

onMounted(() => {
  loadActivities()
})
</script>

<style scoped>
.activity-card {
  border: 1px solid #eee;
  padding: 20px;
  margin-bottom: 15px;
  border-radius: 8px;
}

.quota-info {
  margin: 15px 0;
}

.quota-full {
  color: #F56C6C;
  font-weight: bold;
}

.quota-available {
  color: #67C23A;
}
</style>
```

---

## React 集成示例

```jsx
import React, { useState, useEffect } from 'react'
import { Tag, Progress, Button, message } from 'antd'
import { getActivityList, batchGetActivityQuota } from '@/api/activity'

const ActivityList = () => {
  const [activities, setActivities] = useState([])
  const [loading, setLoading] = useState(false)

  // 加载活动列表和名额
  useEffect(() => {
    loadActivities()
  }, [])

  const loadActivities = async () => {
    setLoading(true)
    try {
      const res = await getActivityList()
      if (res.code === 200) {
        const activityList = res.data.records
        
        // 批量加载名额
        const activityIds = activityList.map(a => a.id)
        const quotaRes = await batchGetActivityQuota(activityIds)
        
        if (quotaRes.code === 200) {
          const quotaMap = new Map(
            quotaRes.data.map(q => [q.activityId, q])
          )
          
          const activitiesWithQuota = activityList.map(activity => ({
            ...activity,
            quota: quotaMap.get(activity.id)
          }))
          
          setActivities(activitiesWithQuota)
        }
      }
    } catch (error) {
      message.error('加载失败')
    } finally {
      setLoading(false)
    }
  }

  const getProgressStatus = (rate) => {
    if (rate >= 90) return 'exception'
    if (rate >= 70) return 'normal'
    return 'success'
  }

  return (
    <div className="activity-list">
      {activities.map(activity => (
        <div key={activity.id} className="activity-card">
          <h3>{activity.title}</h3>
          
          {activity.quota && (
            <div className="quota-info">
              {activity.quota.isFull ? (
                <Tag color="red">名额已满</Tag>
              ) : (
                <>
                  <Tag color="green">
                    剩余 {activity.quota.remainingQuota} 个名额
                  </Tag>
                  <Progress 
                    percent={activity.quota.usageRate}
                    status={getProgressStatus(activity.quota.usageRate)}
                  />
                </>
              )}
            </div>
          )}
          
          <Button 
            type="primary" 
            disabled={activity.quota?.isFull}
            onClick={() => handleJoin(activity.id)}
          >
            {activity.quota?.isFull ? '名额已满' : '立即报名'}
          </Button>
        </div>
      ))}
    </div>
  )
}

export default ActivityList
```

---

## 最佳实践

### 1. 缓存策略
- 系统已在后端使用 Redis 缓存(5分钟过期)
- 前端建议在列表页批量查询,详情页单独查询
- 用户报名成功后,主动刷新该活动的名额信息

### 2. 实时更新
```javascript
// 报名成功后刷新名额
async function joinActivity(activityId) {
  try {
    const res = await joinActivityApi(activityId)
    if (res.code === 200) {
      // 报名成功,刷新名额
      const quotaRes = await getActivityQuota(activityId)
      if (quotaRes.code === 200) {
        updateActivityQuota(activityId, quotaRes.data)
      }
    }
  } catch (error) {
    console.error('报名失败', error)
  }
}
```

### 3. 错误处理
```javascript
async function loadQuota(activityId) {
  try {
    const res = await getActivityQuota(activityId)
    if (res.code === 200) {
      return res.data
    } else {
      // 活动不存在或未设置名额限制
      console.warn(res.message)
      return null
    }
  } catch (error) {
    console.error('网络错误', error)
    return null
  }
}
```

### 4. 性能优化
```javascript
// 使用防抖避免频繁请求
import { debounce } from 'lodash-es'

const loadQuotaDebounced = debounce(async (activityId) => {
  const res = await getActivityQuota(activityId)
  // 处理响应...
}, 300)
```

---

## 注意事项

1. **名额计算规则**:
   - 已使用名额 = 已参与人数 + 待支付订单数
   - 待支付订单会预留名额,避免超卖

2. **并发安全**:
   - 后端使用分布式锁保证并发安全
   - 前端无需特殊处理

3. **缓存时效**:
   - Redis 缓存 5 分钟自动过期
   - 用户操作(报名/取消)会立即清除缓存

4. **兼容性**:
   - 如果活动未设置名额限制(`maxParticipants` 为 null),接口返回 null
   - 前端应做好空值判断

---

## 常见问题

**Q: 为什么名额显示不准确?**
A: 可能是缓存未更新,等待5分钟或用户进行操作后会自动刷新。

**Q: 可以实时监听名额变化吗?**
A: 建议使用轮询(每30秒)或在用户操作后主动刷新,WebSocket 实时推送可在后续版本考虑。

**Q: 批量查询最多支持多少个活动?**
A: 理论上没有限制,但建议单次不超过 50 个,以保证响应速度。

---

## 更新日志

- **2025-12-08**: 初始版本,支持单个/批量查询活动名额
