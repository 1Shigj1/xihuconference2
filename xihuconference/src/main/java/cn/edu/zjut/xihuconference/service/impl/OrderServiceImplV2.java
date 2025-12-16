package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.Activity;
import cn.edu.zjut.xihuconference.entity.Order;
import cn.edu.zjut.xihuconference.mapper.OrderMapper;
import cn.edu.zjut.xihuconference.service.ActivityParticipationService;
import cn.edu.zjut.xihuconference.service.ActivityService;
import cn.edu.zjut.xihuconference.service.MessageProducerService;
import cn.edu.zjut.xihuconference.service.OrderService;
import cn.edu.zjut.xihuconference.util.RedisLockUtil;
import cn.edu.zjut.xihuconference.util.RedisUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

/**
 * 订单Service（高并发优化版）
 * 
 * 优化要点：
 * 1. 使用分布式锁防止重复支付
 * 2. 使用Redis缓存订单状态
 * 3. 异步处理支付回调
 * 4. 超时订单自动取消
 */
@Slf4j
@Service("orderServiceV2")
public class OrderServiceImplV2 extends ServiceImpl<OrderMapper, Order> 
        implements OrderService {

    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("activityParticipationServiceV2")
    private ActivityParticipationService participationService;
    
    @Autowired
    private ActivityService activityService;
    
    @Autowired
    private RedisUtil redisUtil;
    
    @Autowired
    private RedisLockUtil redisLockUtil;
    
    @Autowired
    private cn.edu.zjut.xihuconference.service.AlipayService alipayService;
    
    @Autowired
    private cn.edu.zjut.xihuconference.service.ActivityQuotaService activityQuotaService;
    
    @Autowired
    private MessageProducerService messageProducer;
    
    private static final String ORDER_LOCK_KEY = "order:lock:";
    private static final String ORDER_CACHE_KEY = "order:cache:";
    private static final Integer ORDER_TIMEOUT_MINUTES = 15; // 订单15分钟超时

    /**
     * 创建订单（高并发优化版）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Order createOrder(Long userId, Long activityId, Long conferenceId, BigDecimal amount) {
        String lockKey = ORDER_LOCK_KEY + userId + ":" + activityId;
        
        try {
            // 1. 获取分布式锁（防止重复下单）
            boolean locked = redisLockUtil.tryLock(lockKey, 1, 5, TimeUnit.SECONDS);
            if (!locked) {
                throw new RuntimeException("下单请求过于频繁，请稍后再试");
            }
            // 2. 检查是否已有未支付订单
            Order existingOrder = this.lambdaQuery()
                    .eq(Order::getUserId, userId)
                    .eq(Order::getActivityId, activityId)
                    .eq(Order::getStatus, 0) // 待支付
                    .orderByDesc(Order::getCreateTime)
                    .last("LIMIT 1")
                    .one();
            
            if (existingOrder != null) {
                // 检查订单是否超时
                LocalDateTime createTime = existingOrder.getCreateTime();
                LocalDateTime expireTime = createTime.plusMinutes(ORDER_TIMEOUT_MINUTES);
                
                if (LocalDateTime.now().isBefore(expireTime)) {
                    log.info("返回已存在的未支付订单: orderNo={}", existingOrder.getOrderNo());
                    return existingOrder;
                } else {
                    // 订单已超时，取消旧订单
                    existingOrder.setStatus(2); // 已取消
                    this.updateById(existingOrder);
                    log.info("取消超时订单: orderNo={}", existingOrder.getOrderNo());
                }
            }
            
            // 3. 查询活动信息
            Activity activity = activityService.getById(activityId);
            if (activity == null) {
                throw new RuntimeException("活动不存在");
            }
            
            if (!activity.getIsPaid()) {
                throw new RuntimeException("该活动为免费活动");
            }
            
            // 4. 生成唯一订单号
            String orderNo = generateOrderNo(userId);
            
            // 5. 创建订单
            Order order = new Order();
            order.setOrderNo(orderNo);
            order.setUserId(userId);
            order.setActivityId(activityId);
            order.setConferenceId(conferenceId);
            order.setAmount(amount);
            order.setStatus(0); // 待支付
            
            boolean saved = this.save(order);
            
            if (saved) {
                // 6. 预先扣减名额（付费活动）
                // 在保存订单后扣减，如果扣减失败（名额已满），抛出异常回滚订单
                boolean quotaDecreased = activityQuotaService.decreaseQuota(activityId);
                if (!quotaDecreased) {
                    throw new RuntimeException("活动名额已满");
                }

                // 7. 缓存订单信息
                cacheOrder(order);
                
                log.info("创建订单成功: orderNo={}, userId={}, activityId={}, amount={}", 
                        orderNo, userId, activityId, amount);
                
                return order;
            }
            
            throw new RuntimeException("订单创建失败");
            
        } catch (Exception e) {
            log.error("创建订单失败: userId={}, activityId={}", userId, activityId, e);
            throw e;
        } finally {
            redisLockUtil.unlock(lockKey);
        }
    }

    /**
     * 支付订单（高并发优化版）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean payOrder(String orderNo) {
        String lockKey = ORDER_LOCK_KEY + "pay:" + orderNo;
        
        try {
            // 1. 获取分布式锁（防止重复支付）
            boolean locked = redisLockUtil.tryLock(lockKey, 2, 10, TimeUnit.SECONDS);
            if (!locked) {
                log.warn("支付请求过于频繁: orderNo={}", orderNo);
                throw new RuntimeException("支付请求过于频繁");
            }
            
            // 2. 为了保证数据一致性，支付时强制从数据库查询最新状态
            Order order = this.lambdaQuery()
                    .eq(Order::getOrderNo, orderNo)
                    .one();
            
            if (order == null) {
                throw new RuntimeException("订单不存在");
            }
            
            // 3. 检查订单状态
            if (order.getStatus() == 1) {
                log.info("订单已支付: orderNo={}", orderNo);
                return true;
            }
            
            if (order.getStatus() == 2) {
                throw new RuntimeException("订单已取消");
            }
            
            // 4. 检查订单是否超时 (收到支付成功回调时，即使超时也尽量成交，除非已被定时任务取消)
            // 如果订单状态仍为0，说明定时任务尚未取消该订单（名额未释放），可以直接成交
            // 因此移除此处的超时强制取消逻辑
            /*
            LocalDateTime createTime = order.getCreateTime();
            LocalDateTime expireTime = createTime.plusMinutes(ORDER_TIMEOUT_MINUTES);
            
            if (LocalDateTime.now().isAfter(expireTime)) {
                order.setStatus(3); // 已取消
                this.updateById(order);
                clearOrderCache(orderNo);
                throw new RuntimeException("订单已超时");
            }
            */
            
            // 5. 更新订单状态及支付时间
            order.setStatus(1);
            order.setPaymentTime(LocalDateTime.now());
            boolean updateSuccess = this.updateById(order);
            
            if (updateSuccess) {
                // 6. 清除订单缓存
                clearOrderCache(orderNo);
                
                // 7. 异步创建活动参与记录
                // 注意：名额已在创建订单时扣减，此处joinActivity(source="PAID")不会再次扣减
                try {
                    participationService.joinActivity(
                            order.getUserId(), 
                            order.getActivityId(), 
                            "WEB");
                } catch (Exception e) {
                    log.error("支付后创建参与记录失败(不影响订单状态): orderNo={}", orderNo, e);
                    // 不抛出异常，避免回滚支付状态
                }
                
                // 8. 发送支付成功通知（异步）
                try {
                    Activity activity = activityService.getById(order.getActivityId());
                    messageProducer.sendNotificationMessage(
                            order.getUserId(),
                            "支付成功",
                            "您已成功支付活动：" + (activity != null ? activity.getTitle() : "")
                    );
                } catch (Exception e) {
                    log.error("发送支付成功通知失败: userId={}", order.getUserId(), e);
                }
                
                // 9. 发送积分奖励（支付成功奖励积分）
                try {
                    int rewardPoints = order.getAmount().multiply(new BigDecimal("10")).intValue();
                    messageProducer.sendPointMessage(
                            order.getUserId(),
                            rewardPoints,
                            "活动支付奖励"
                    );
                } catch (Exception e) {
                    log.error("发送积分奖励失败: userId={}", order.getUserId(), e);
                }
                
                log.info("支付成功: orderNo={}, userId={}, amount={}", 
                        orderNo, order.getUserId(), order.getAmount());
                
                return true;
            }
            
            return false;
            
        } catch (Exception e) {
            log.error("支付失败: orderNo={}", orderNo, e);
            throw e;
        } finally {
            redisLockUtil.unlock(lockKey);
        }
    }

    /**
     * 生成唯一订单号
     */
    private String generateOrderNo(Long userId) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"));
        String userSuffix = String.format("%04d", userId % 10000);
        return "ORDER" + timestamp + userSuffix;
    }

    /**
     * 缓存订单信息
     */
    private void cacheOrder(Order order) {
        String cacheKey = ORDER_CACHE_KEY + order.getOrderNo();
        redisUtil.set(cacheKey, order, ORDER_TIMEOUT_MINUTES + 10, TimeUnit.MINUTES);
    }

    /**
     * 从缓存获取订单
     */
    @Cacheable(value = "orders", key = "#orderNo")
    private Order getOrderFromCache(String orderNo) {
        String cacheKey = ORDER_CACHE_KEY + orderNo;
        Object obj = redisUtil.get(cacheKey);
        return obj != null ? (Order) obj : null;
    }

    /**
     * 清除订单缓存
     */
    @CacheEvict(value = "orders", key = "#orderNo")
    private void clearOrderCache(String orderNo) {
        String cacheKey = ORDER_CACHE_KEY + orderNo;
        redisUtil.delete(cacheKey);
    }

    /**
     * 申请退款
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public String requestRefund(String orderNo, String reason) {
        Order order = this.lambdaQuery().eq(Order::getOrderNo, orderNo).one();
        if (order == null) throw new RuntimeException("订单不存在");
        
        // 只有已支付状态可以申请退款
        if (order.getStatus() != 1) {
            throw new RuntimeException("当前订单状态无法申请退款");
        }
        
        // 检查是否已有处理中的退款
        if (order.getStatus() == 3) {
            throw new RuntimeException("退款申请已提交，请勿重复申请");
        }

        Activity activity = activityService.getById(order.getActivityId());
        if (activity == null) throw new RuntimeException("活动不存在");

        // 规则：活动开始前24小时可自动退款
        LocalDateTime deadline = activity.getStartTime().minusHours(24);
        
        if (LocalDateTime.now().isBefore(deadline)) {
            // 满足自动退款条件
            try {
                // 调用支付宝退款接口
                boolean success = alipayService.refund(orderNo, order.getAmount(), reason);
                if (success) {
                    order.setStatus(4); // 4=已退款
                    order.setRefundTime(LocalDateTime.now());
                    order.setRefundReason(reason);
                    this.updateById(order);
                    
                    // 恢复名额
                    activityQuotaService.increaseQuota(order.getActivityId());
                    
                    // 取消参与记录
                    participationService.cancelActivity(order.getUserId(), order.getActivityId());
                    
                    // 清除缓存
                    clearOrderCache(orderNo);
                    
                    return "退款成功";
                } else {
                    throw new RuntimeException("支付宝退款接口调用失败");
                }
            } catch (Exception e) {
                log.error("自动退款失败: orderNo={}", orderNo, e);
                // 自动退款失败转为人工审核
                order.setStatus(3); // 3=退款审核中
                String errorMsg = e.getMessage();
                // 截取部分错误信息避免过长
                if (errorMsg != null && errorMsg.length() > 100) {
                    errorMsg = errorMsg.substring(0, 100) + "...";
                }
                order.setRefundReason(reason + " (自动退款失败: " + errorMsg + ")");
                this.updateById(order);
                clearOrderCache(orderNo);
                return "系统自动退款接口调用失败: " + errorMsg + "，已转为人工审核";
            }
        } else {
            // 不满足自动退款条件，转人工审核
            order.setStatus(3); // 3=退款审核中
            order.setRefundReason(reason);
            this.updateById(order);
            clearOrderCache(orderNo);
            return "退款申请已提交，等待管理员审核";
        }
    }

    /**
     * 审核退款
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void auditRefund(String orderNo, boolean approved, String rejectReason) {
        Order order = this.lambdaQuery().eq(Order::getOrderNo, orderNo).one();
        if (order == null) throw new RuntimeException("订单不存在");
        
        if (order.getStatus() != 3) {
            throw new RuntimeException("该订单不在退款审核状态");
        }

        if (approved) {
            try {
                boolean success = alipayService.refund(orderNo, order.getAmount(), order.getRefundReason());
                if (success) {
                    order.setStatus(4); // 4=已退款
                    order.setRefundTime(LocalDateTime.now());
                    this.updateById(order);
                    
                    // 恢复名额
                    activityQuotaService.increaseQuota(order.getActivityId());
                    
                    // 取消参与记录
                    participationService.cancelActivity(order.getUserId(), order.getActivityId());
                    
                    // 发送通知
                    messageProducer.sendNotificationMessage(
                            order.getUserId(),
                            "退款成功",
                            "您的订单 " + orderNo + " 退款申请已通过"
                    );
                } else {
                    throw new RuntimeException("支付宝退款接口调用失败");
                }
            } catch (Exception e) {
                log.error("审核退款失败: orderNo={}", orderNo, e);
                throw new RuntimeException("退款操作失败: " + e.getMessage());
            }
        } else {
            order.setStatus(5); // 5=退款驳回
            order.setRejectReason(rejectReason);
            this.updateById(order);
            
            // 发送通知
            messageProducer.sendNotificationMessage(
                    order.getUserId(),
                    "退款拒绝",
                    "您的订单 " + orderNo + " 退款申请已被拒绝，原因：" + rejectReason
            );
        }
        clearOrderCache(orderNo);
    }

    /**
     * 批量取消超时订单（定时任务调用）
     */
    @Override
    public void cancelExpiredOrders() {
        LocalDateTime expireTime = LocalDateTime.now().minusMinutes(ORDER_TIMEOUT_MINUTES);
        
        // 查询超时未支付的活动订单
        java.util.List<Order> expiredOrders = this.lambdaQuery()
                .eq(Order::getStatus, 0)
                .lt(Order::getCreateTime, expireTime)
                .isNotNull(Order::getActivityId) // 只处理活动订单
                .list();
        
        if (!expiredOrders.isEmpty()) {
            // 批量更新订单状态为已取消
            this.lambdaUpdate()
                    .eq(Order::getStatus, 0)
                    .lt(Order::getCreateTime, expireTime)
                    .set(Order::getStatus, 2)
                    .update();
            
            // 释放名额并清除缓存
            for (Order order : expiredOrders) {
                clearOrderCache(order.getOrderNo());
                // 恢复名额
                if (order.getActivityId() != null) {
                    activityQuotaService.increaseQuota(order.getActivityId());
                }
            }
            
            log.info("已取消 {} 个超时订单", expiredOrders.size());
        }
    }

    /**
     * 重试自动退款失败的订单（定时任务调用）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void retryAutoRefunds() {
        // 查询状态为3（退款审核中）且退款原因包含"自动退款失败"的订单
        java.util.List<Order> failedRefundOrders = this.lambdaQuery()
                .eq(Order::getStatus, 3)
                .like(Order::getRefundReason, "自动退款失败")
                .list();

        for (Order order : failedRefundOrders) {
            try {
                // 提取原始退款原因（去除自动添加的错误后缀）
                String originalReason = order.getRefundReason();
                if (originalReason.contains(" (自动退款失败")) {
                    originalReason = originalReason.substring(0, originalReason.indexOf(" (自动退款失败"));
                }

                log.info("正在重试自动退款: orderNo={}", order.getOrderNo());
                
                // 再次尝试退款
                boolean success = alipayService.refund(order.getOrderNo(), order.getAmount(), originalReason);
                
                if (success) {
                    order.setStatus(4); // 4=已退款
                    order.setRefundTime(LocalDateTime.now());
                    order.setRefundReason(originalReason); // 恢复原始原因
                    this.updateById(order);
                    
                    // 恢复名额
                    activityQuotaService.increaseQuota(order.getActivityId());
                    
                    // 取消参与记录
                    participationService.cancelActivity(order.getUserId(), order.getActivityId());
                    
                    // 清除缓存
                    clearOrderCache(order.getOrderNo());
                    
                    // 发送通知
                    messageProducer.sendNotificationMessage(
                            order.getUserId(),
                            "退款成功",
                            "您的订单 " + order.getOrderNo() + " 系统自动重试退款成功"
                    );
                    
                    log.info("订单 {} 自动重试退款成功", order.getOrderNo());
                }
            } catch (Exception e) {
                log.error("订单 {} 自动重试退款再次失败: {}", order.getOrderNo(), e.getMessage());
                // 保持状态不变，更新错误信息的时间戳，以便知道还在重试
                // 不做任何状态变更，等待下一次重试或管理员介入
            }
        }
    }
}
