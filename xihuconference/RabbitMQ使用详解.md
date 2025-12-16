# RabbitMQ 在西湖论剑会议系统中的使用详解

## 📋 目录
1. [架构概述](#架构概述)
2. [核心概念](#核心概念)
3. [配置详解](#配置详解)
4. [队列设计](#队列设计)
5. [生产者使用](#生产者使用)
6. [消费者使用](#消费者使用)
7. [实际业务场景](#实际业务场景)
8. [高级特性](#高级特性)
9. [最佳实践](#最佳实践)

---

## 一、架构概述

### 1.1 为什么使用 RabbitMQ？

在本项目中，RabbitMQ 主要解决以下问题：

```
同步操作 → 异步处理
┌─────────────────┐
│  Controller     │
│  (处理请求)     │
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│  Service        │ ← 核心业务逻辑(快速返回)
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│  RabbitMQ       │ ← 异步任务(后台处理)
│  消息队列       │
└────────┬────────┘
         │
         ▼
┌─────────────────┐
│  Consumer       │ ← 消费消息并处理
│  (异步执行)     │    • 发送通知
└─────────────────┘    • 更新积分
                        • 发送邮件
                        • 记录日志
```

**优势**：
- ✅ **解耦**: 核心业务与辅助功能分离
- ✅ **异步**: 提升接口响应速度
- ✅ **削峰**: 应对高并发场景
- ✅ **可靠**: 消息持久化，防止丢失
- ✅ **重试**: 失败自动重试机制

---

## 二、核心概念

### 2.1 RabbitMQ 基础组件

```
Producer → Exchange → Queue → Consumer
(生产者)   (交换机)   (队列)   (消费者)
```

#### **Exchange (交换机)**
- 接收生产者发送的消息
- 根据路由规则分发到队列
- 本项目使用 **DirectExchange** (直连交换机)

#### **Queue (队列)**
- 存储消息
- FIFO (先进先出) 模式
- 支持持久化

#### **Binding (绑定)**
- 连接 Exchange 和 Queue
- 通过 RoutingKey 匹配

#### **RoutingKey (路由键)**
- 消息路由的关键字
- 例如: `point.add`, `notification.send`

### 2.2 工作流程

```
1. 生产者发送消息
   rabbitTemplate.convertAndSend(exchange, routingKey, message)

2. Exchange 接收消息
   根据 routingKey 路由到对应队列

3. 队列存储消息
   持久化到磁盘，防止丢失

4. 消费者监听队列
   @RabbitListener(queues = "队列名")

5. 处理消息
   执行业务逻辑

6. 确认消息
   channel.basicAck() 或 channel.basicNack()
```

---

## 三、配置详解

### 3.1 连接配置

**application.properties**
```properties
# RabbitMQ 基础配置
spring.rabbitmq.host=116.62.227.162    # 服务器地址
spring.rabbitmq.port=5672               # AMQP 端口
spring.rabbitmq.username=admin          # 用户名
spring.rabbitmq.password=123456         # 密码
spring.rabbitmq.virtual-host=/          # 虚拟主机

# 发布确认机制
spring.rabbitmq.publisher-confirm-type=correlated   # 消息到达 Exchange 确认
spring.rabbitmq.publisher-returns=true              # 消息到达 Queue 确认

# 消费者配置
spring.rabbitmq.listener.simple.acknowledge-mode=manual  # 手动确认消息
spring.rabbitmq.listener.simple.prefetch=1               # 每次取1条消息
spring.rabbitmq.listener.simple.retry.enabled=true       # 启用重试
```

### 3.2 Java 配置类

**RabbitMQConfig.java** - 完整配置

```java
@Configuration
public class RabbitMQConfig {

    // ========== 1. 消息转换器 ==========
    @Bean
    public MessageConverter messageConverter() {
        // 使用 JSON 格式传输消息
        return new Jackson2JsonMessageConverter();
    }

    // ========== 2. RabbitTemplate 配置 ==========
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        
        // 消息发送到交换机确认
        template.setConfirmCallback((correlationData, ack, cause) -> {
            if (!ack) {
                System.err.println("消息发送失败: " + cause);
            }
        });
        
        // 消息发送到队列确认
        template.setReturnsCallback(returned -> {
            System.err.println("消息路由失败: " + returned.getMessage());
        });
        
        return template;
    }

    // ========== 3. 监听器容器工厂 ==========
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = 
            new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter());
        factory.setConcurrentConsumers(3);      // 并发消费者数量
        factory.setMaxConcurrentConsumers(10);  // 最大并发数
        factory.setPrefetchCount(1);            // 预取消息数
        return factory;
    }
}
```

---

## 四、队列设计

### 4.1 队列命名规范

本项目采用模块化命名：`{模块}.{功能}.{类型}`

| 队列名 | 用途 | 绑定的 Exchange | RoutingKey |
|--------|------|----------------|------------|
| `point.queue` | 积分处理 | `point.exchange` | `point.add` |
| `notification.queue` | 通知发送 | `notification.exchange` | `notification.send` |
| `order.pay.queue` | 订单支付 | `order.pay.exchange` | `order.pay` |
| `activity.join.queue` | 活动报名 | `activity.join.exchange` | `activity.join` |
| `live.stat.queue` | 直播统计 | `live.stat.exchange` | `live.stat` |
| `dead.letter.queue` | 死信队列 | `dead.letter.exchange` | `dead.letter` |

### 4.2 队列配置示例

#### **积分队列配置**

```java
// 1. 定义队列
@Bean
public Queue pointQueue() {
    return QueueBuilder.durable(POINT_QUEUE)              // 持久化队列
            .deadLetterExchange(DEAD_LETTER_EXCHANGE)     // 绑定死信交换机
            .deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY) // 死信路由键
            .build();
}

// 2. 定义交换机
@Bean
public DirectExchange pointExchange() {
    return new DirectExchange(POINT_EXCHANGE);
}

// 3. 绑定队列和交换机
@Bean
public Binding pointBinding() {
    return BindingBuilder
            .bind(pointQueue())
            .to(pointExchange())
            .with(POINT_ROUTING_KEY);
}
```

### 4.3 死信队列 (DLX)

**作用**: 处理失败的消息

```
普通队列处理失败 → 自动路由到死信队列 → 人工干预或重新处理
```

**触发条件**:
- 消息被拒绝 (basicNack/basicReject 且 requeue=false)
- 消息过期 (TTL 超时)
- 队列达到最大长度

**配置**:
```java
@Bean
public Queue deadLetterQueue() {
    return QueueBuilder.durable(DEAD_LETTER_QUEUE).build();
}

@Bean
public DirectExchange deadLetterExchange() {
    return new DirectExchange(DEAD_LETTER_EXCHANGE);
}

@Bean
public Binding deadLetterBinding() {
    return BindingBuilder
            .bind(deadLetterQueue())
            .to(deadLetterExchange())
            .with(DEAD_LETTER_ROUTING_KEY);
}
```

---

## 五、生产者使用

### 5.1 MessageProducerService 服务类

**核心方法**:

```java
@Service
public class MessageProducerService {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    /**
     * 发送积分消息
     */
    public void sendPointMessage(Long userId, Integer points, String reason) {
        try {
            // 1. 构建消息对象
            PointMessage message = new PointMessage(userId, points, reason);
            
            // 2. 发送到 RabbitMQ
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.POINT_EXCHANGE,     // 交换机
                    RabbitMQConfig.POINT_ROUTING_KEY,  // 路由键
                    message                             // 消息内容
            );
            
            log.info("发送积分消息成功: userId={}, points={}", userId, points);
        } catch (Exception e) {
            log.error("发送积分消息失败", e);
        }
    }

    /**
     * 发送通知消息
     */
    public void sendNotificationMessage(Long userId, String title, String content) {
        try {
            NotificationMessage message = new NotificationMessage(userId, title, content);
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.NOTIFICATION_EXCHANGE,
                    RabbitMQConfig.NOTIFICATION_ROUTING_KEY,
                    message
            );
            log.info("发送通知消息成功: userId={}, title={}", userId, title);
        } catch (Exception e) {
            log.error("发送通知消息失败", e);
        }
    }
}
```

### 5.2 消息实体类

```java
// 积分消息
public static class PointMessage {
    private Long userId;       // 用户ID
    private Integer points;    // 积分数量
    private String reason;     // 获取原因
    private Long timestamp;    // 时间戳
    
    public PointMessage(Long userId, Integer points, String reason) {
        this.userId = userId;
        this.points = points;
        this.reason = reason;
        this.timestamp = System.currentTimeMillis();
    }
}

// 通知消息
public static class NotificationMessage {
    private Long userId;       // 用户ID
    private String title;      // 通知标题
    private String content;    // 通知内容
    private Long timestamp;    // 时间戳
    
    public NotificationMessage(Long userId, String title, String content) {
        this.userId = userId;
        this.title = title;
        this.content = content;
        this.timestamp = System.currentTimeMillis();
    }
}
```

---

## 六、消费者使用

### 6.1 MessageConsumerService 服务类

**核心方法**:

```java
@Service
public class MessageConsumerService {

    @Autowired
    private PointService pointService;

    /**
     * 消费积分消息
     */
    @RabbitListener(queues = RabbitMQConfig.POINT_QUEUE)
    public void consumePointMessage(
            PointMessage message,        // 消息内容
            Message amqpMessage,         // AMQP 消息元数据
            Channel channel) {           // 消息通道
        
        long deliveryTag = amqpMessage.getMessageProperties().getDeliveryTag();
        
        try {
            log.info("收到积分消息: userId={}, points={}", 
                    message.getUserId(), message.getPoints());
            
            // 执行业务逻辑 - 添加积分
            pointService.addPoints(
                    message.getUserId(), 
                    3,  // changeType=3 表示其他类型
                    message.getPoints(), 
                    message.getReason()
            );
            
            // 手动确认消息 (ACK)
            channel.basicAck(deliveryTag, false);
            log.info("积分消息处理成功");
            
        } catch (Exception e) {
            log.error("积分消息处理失败", e);
            try {
                // 消息处理失败，重新入队 (NACK)
                channel.basicNack(deliveryTag, false, true);
            } catch (Exception ex) {
                log.error("消息重新入队失败", ex);
            }
        }
    }

    /**
     * 消费通知消息
     */
    @RabbitListener(queues = RabbitMQConfig.NOTIFICATION_QUEUE)
    public void consumeNotificationMessage(
            NotificationMessage message, 
            Message amqpMessage, 
            Channel channel) {
        
        long deliveryTag = amqpMessage.getMessageProperties().getDeliveryTag();
        
        try {
            log.info("收到通知消息: userId={}, title={}", 
                    message.getUserId(), message.getTitle());
            
            // TODO: 处理通知逻辑
            // - 发送站内信
            // - 推送消息 (WebSocket/极光推送)
            // - 发送邮件
            // - 发送短信
            
            // 手动确认消息
            channel.basicAck(deliveryTag, false);
            log.info("通知消息处理成功");
            
        } catch (Exception e) {
            log.error("通知消息处理失败", e);
            try {
                channel.basicNack(deliveryTag, false, true);
            } catch (Exception ex) {
                log.error("消息重新入队失败", ex);
            }
        }
    }
}
```

### 6.2 消息确认机制

#### **手动确认 (Manual Acknowledgment)**

```java
// ACK - 确认消息已成功处理
channel.basicAck(deliveryTag, false);

// NACK - 拒绝消息并重新入队
channel.basicNack(deliveryTag, false, true);

// REJECT - 拒绝消息不重新入队
channel.basicReject(deliveryTag, false);
```

**参数说明**:
- `deliveryTag`: 消息的唯一标识
- `multiple`: 是否批量确认 (false=单条确认)
- `requeue`: 是否重新入队 (true=重新入队, false=丢弃或进入死信队列)

---

## 七、实际业务场景

### 场景 1: 活动报名 - 异步发送通知

**业务流程**:
```
用户点击报名 → 扣减名额 → 创建报名记录 → 返回成功 → 异步发送通知
                                              ↓
                                         RabbitMQ 队列
                                              ↓
                                         发送站内信/推送
```

**代码实现**:

```java
// ActivityParticipationServiceImplV2.java

@Transactional
public boolean joinActivity(Long userId, Long activityId, String sourceType) {
    // 1. 分布式锁防止重复报名
    String lockKey = JOIN_LOCK_KEY + userId + ":" + activityId;
    boolean locked = redisLockUtil.tryLock(lockKey, 1, 5, TimeUnit.SECONDS);
    
    try {
        // 2. 检查是否已报名
        if (hasJoined(userId, activityId)) {
            throw new RuntimeException("您已报名该活动");
        }
        
        // 3. 扣减活动名额
        if (!decrementQuota(activityId, activity.getMaxParticipants())) {
            throw new RuntimeException("活动名额已满");
        }
        
        // 4. 创建报名记录
        ActivityParticipation participation = new ActivityParticipation();
        participation.setUserId(userId);
        participation.setActivityId(activityId);
        this.save(participation);
        
        // 5. 发送报名成功通知 (异步 - RabbitMQ)
        messageProducer.sendNotificationMessage(
            userId,
            "报名成功",
            "您已成功报名活动：" + activity.getTitle()
        );
        
        return true;
    } finally {
        redisLockUtil.unlock(lockKey);
    }
}
```

**时序图**:
```
用户 → Controller → Service → RabbitMQ → Consumer → 发送通知
       (报名)      (处理)     (入队)      (出队)     (完成)
       200ms       50ms       5ms         ---       异步
       
总响应时间: 255ms (不包括发送通知)
```

---

### 场景 2: 订单支付 - 积分奖励和通知

**业务流程**:
```
支付成功 → 更新订单状态 → 创建参与记录 → 返回成功
                                          ↓
                            RabbitMQ (2条消息并行)
                                    ↙          ↘
                          积分队列              通知队列
                            ↓                    ↓
                      添加积分              发送支付通知
```

**代码实现**:

```java
// OrderServiceImplV2.java

@Transactional
public boolean processPayment(String orderNo, String tradeNo) {
    String lockKey = ORDER_LOCK_KEY + orderNo;
    
    try {
        // 1. 查询订单
        Order order = this.lambdaQuery()
                .eq(Order::getOrderNo, orderNo)
                .one();
        
        // 2. 更新订单状态
        order.setStatus(1);  // 已支付
        order.setTradeNo(tradeNo);
        order.setPayTime(LocalDateTime.now());
        boolean updateSuccess = this.updateById(order);
        
        if (updateSuccess) {
            // 3. 创建活动参与记录
            participationService.joinActivity(
                    order.getUserId(), 
                    order.getActivityId(), 
                    "PAID");
            
            // 4. 发送支付成功通知 (异步 - RabbitMQ)
            Activity activity = activityService.getById(order.getActivityId());
            messageProducer.sendNotificationMessage(
                    order.getUserId(),
                    "支付成功",
                    "您已成功支付活动：" + activity.getTitle()
            );
            
            // 5. 发送积分奖励 (异步 - RabbitMQ)
            int rewardPoints = order.getAmount()
                    .multiply(new BigDecimal("10"))
                    .intValue();
            messageProducer.sendPointMessage(
                    order.getUserId(),
                    rewardPoints,
                    "活动支付奖励"
            );
            
            return true;
        }
    } finally {
        redisLockUtil.unlock(lockKey);
    }
    
    return false;
}
```

**优势**:
- ✅ 支付接口快速返回 (不等待积分和通知处理)
- ✅ 积分和通知异步并行处理
- ✅ 失败自动重试，保证最终一致性

---

### 场景 3: 抽奖中奖 - 异步通知

**业务流程**:
```
抽奖 → 扣减库存 → 记录中奖 → 返回结果 → 异步发送中奖通知
                                         ↓
                                    RabbitMQ
                                         ↓
                                   发送站内信/推送
```

**代码实现**:

```java
// LotteryServiceImplV2.java

@Transactional
public Prize drawLottery(Long userId, Long conferenceId) {
    String lockKey = LOTTERY_LOCK_KEY + userId;
    
    try {
        // 1. 获取分布式锁
        boolean locked = redisLockUtil.tryLock(lockKey, 1, 5, TimeUnit.SECONDS);
        if (!locked) {
            throw new RuntimeException("抽奖请求过于频繁");
        }
        
        // 2. 扣除积分
        pointService.deductPoints(userId, 100, "抽奖消费");
        
        // 3. 随机抽取奖品
        Prize wonPrize = selectPrizeByProbability(conferenceId);
        
        if (wonPrize != null) {
            // 4. 扣减库存 (Redis 原子操作)
            Long remainStock = redisUtil.decrement(PRIZE_STOCK_KEY + wonPrize.getId());
            
            if (remainStock >= 0) {
                // 5. 记录中奖
                saveLotteryRecord(userId, wonPrize.getId(), true);
                
                // 6. 发送中奖通知 (异步 - RabbitMQ)
                messageProducerService.sendNotificationMessage(
                    userId, 
                    "中奖通知", 
                    "恭喜您抽中：" + wonPrize.getName()
                );
                
                return wonPrize;
            }
        }
        
        // 未中奖
        saveLotteryRecord(userId, null, false);
        return null;
        
    } finally {
        redisLockUtil.unlock(lockKey);
    }
}
```

---

## 八、高级特性

### 8.1 消息持久化

**队列持久化**:
```java
@Bean
public Queue pointQueue() {
    return QueueBuilder.durable(POINT_QUEUE).build();  // durable = 持久化
}
```

**消息持久化**:
```java
rabbitTemplate.convertAndSend(
    exchange, 
    routingKey, 
    message,
    msg -> {
        msg.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        return msg;
    }
);
```

### 8.2 消息优先级

```java
@Bean
public Queue priorityQueue() {
    return QueueBuilder.durable("priority.queue")
            .maxPriority(10)  // 设置最大优先级
            .build();
}

// 发送消息时设置优先级
rabbitTemplate.convertAndSend(exchange, routingKey, message, msg -> {
    msg.getMessageProperties().setPriority(5);  // 0-10
    return msg;
});
```

### 8.3 消息过期 (TTL)

```java
// 队列级别 TTL
@Bean
public Queue ttlQueue() {
    return QueueBuilder.durable("ttl.queue")
            .ttl(60000)  // 消息60秒后过期
            .build();
}

// 消息级别 TTL
rabbitTemplate.convertAndSend(exchange, routingKey, message, msg -> {
    msg.getMessageProperties().setExpiration("30000");  // 30秒过期
    return msg;
});
```

### 8.4 延迟队列

**实现方式**: TTL + 死信队列

```
发送消息 → 延迟队列(TTL=30s) → 过期 → 死信交换机 → 目标队列 → 消费
```

```java
// 延迟队列配置
@Bean
public Queue delayQueue() {
    return QueueBuilder.durable("delay.queue")
            .ttl(30000)  // 30秒延迟
            .deadLetterExchange("target.exchange")
            .deadLetterRoutingKey("target.routing.key")
            .build();
}
```

**应用场景**:
- 订单超时自动取消
- 定时提醒通知
- 延迟任务调度

---

## 九、最佳实践

### 9.1 消息幂等性

**问题**: 消息可能被重复消费

**解决方案**: 使用 Redis 记录已处理的消息

```java
@RabbitListener(queues = "point.queue")
public void consumePointMessage(PointMessage message, Channel channel, Message amqpMessage) {
    String messageId = amqpMessage.getMessageProperties().getMessageId();
    String idempotentKey = "msg:processed:" + messageId;
    
    // 检查是否已处理
    if (redisUtil.hasKey(idempotentKey)) {
        log.info("消息已处理，跳过: {}", messageId);
        channel.basicAck(deliveryTag, false);
        return;
    }
    
    try {
        // 处理业务逻辑
        pointService.addPoints(message.getUserId(), message.getPoints(), message.getReason());
        
        // 记录已处理
        redisUtil.set(idempotentKey, "1", 24, TimeUnit.HOURS);
        
        channel.basicAck(deliveryTag, false);
    } catch (Exception e) {
        channel.basicNack(deliveryTag, false, true);
    }
}
```

### 9.2 消息重试策略

**配置重试次数**:
```properties
spring.rabbitmq.listener.simple.retry.enabled=true
spring.rabbitmq.listener.simple.retry.max-attempts=3
spring.rabbitmq.listener.simple.retry.initial-interval=1000
spring.rabbitmq.listener.simple.retry.multiplier=2
spring.rabbitmq.listener.simple.retry.max-interval=10000
```

**代码实现**:
```java
@RabbitListener(queues = "point.queue")
public void consumePointMessage(PointMessage message, Channel channel, Message amqpMessage) {
    int retryCount = getRetryCount(amqpMessage);
    
    try {
        // 处理业务
        pointService.addPoints(...);
        channel.basicAck(deliveryTag, false);
    } catch (Exception e) {
        if (retryCount < 3) {
            // 重试
            channel.basicNack(deliveryTag, false, true);
        } else {
            // 重试次数用尽，进入死信队列
            channel.basicReject(deliveryTag, false);
        }
    }
}
```

### 9.3 监控和告警

**监控指标**:
- 队列消息堆积数量
- 消费速率
- 失败率
- 死信队列消息数

**RabbitMQ Management 控制台**:
```
访问: http://116.62.227.162:15672
用户名: admin
密码: 123456
```

### 9.4 性能优化

#### **1. 批量发送**
```java
List<PointMessage> messages = ...;
for (PointMessage msg : messages) {
    rabbitTemplate.convertAndSend(exchange, routingKey, msg);
}
```

#### **2. 并发消费**
```java
factory.setConcurrentConsumers(3);      // 初始3个消费者
factory.setMaxConcurrentConsumers(10);  // 最大10个消费者
```

#### **3. 预取消息数**
```java
factory.setPrefetchCount(10);  // 每次预取10条消息
```

#### **4. 连接池**
```properties
spring.rabbitmq.cache.connection.mode=channel
spring.rabbitmq.cache.channel.size=50
```

---

## 十、总结

### 10.1 项目中的 RabbitMQ 使用场景

| 场景 | 队列 | 作用 | 优势 |
|------|------|------|------|
| 活动报名 | `notification.queue` | 发送报名成功通知 | 接口快速返回，异步发送通知 |
| 订单支付 | `notification.queue` + `point.queue` | 发送支付通知 + 奖励积分 | 并行处理，提升性能 |
| 抽奖中奖 | `notification.queue` | 发送中奖通知 | 解耦业务逻辑 |
| 积分变更 | `point.queue` | 批量处理积分 | 削峰填谷，防止数据库压力 |

### 10.2 关键设计原则

1. **异步优先**: 非核心业务异步处理
2. **消息持久化**: 防止消息丢失
3. **手动确认**: 确保消息可靠性
4. **死信队列**: 处理异常消息
5. **幂等性**: 防止重复消费
6. **监控告警**: 及时发现问题

### 10.3 代码文件清单

```
config/
  └── RabbitMQConfig.java          # RabbitMQ 配置类

service/
  ├── MessageProducerService.java   # 消息生产者
  └── MessageConsumerService.java   # 消息消费者

业务层使用:
  ├── ActivityParticipationServiceImplV2.java  # 活动报名
  ├── OrderServiceImplV2.java                  # 订单支付
  └── LotteryServiceImplV2.java                # 抽奖
```

### 10.4 下一步优化

- [ ] 引入消息追踪系统
- [ ] 实现消息补偿机制
- [ ] 集成监控告警 (Prometheus + Grafana)
- [ ] 优化消费者并发性能
- [ ] 实现业务级别的消息优先级

---

**文档版本**: v1.0  
**更新日期**: 2024年  
**作者**: 西湖论剑开发团队
