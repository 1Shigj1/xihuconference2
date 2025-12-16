package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.Activity;
import cn.edu.zjut.xihuconference.entity.ActivityParticipation;
import cn.edu.zjut.xihuconference.mapper.ActivityParticipationMapper;
import cn.edu.zjut.xihuconference.service.ActivityParticipationService;
import cn.edu.zjut.xihuconference.service.ActivityService;
import cn.edu.zjut.xihuconference.service.MessageProducerService;
import cn.edu.zjut.xihuconference.util.RedisLockUtil;
import cn.edu.zjut.xihuconference.util.RedisUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 活动报名Service（高并发优化版）
 * 
 * 优化要点：
 * 1. 使用Redis缓存活动剩余名额
 * 2. 使用Redis原子操作扣减名额
 * 3. 使用分布式锁防止重复报名
 * 4. 异步创建报名记录
 */
@Slf4j
@Service("activityParticipationServiceV2")
public class ActivityParticipationServiceImplV2 extends ServiceImpl<ActivityParticipationMapper, ActivityParticipation> 
        implements ActivityParticipationService {

    @Autowired
    private ActivityService activityService;
    
    @Autowired
    private RedisUtil redisUtil;
    
    @Autowired
    private RedisLockUtil redisLockUtil;
    
    @Autowired
    private MessageProducerService messageProducer;
    
    @Autowired
    private cn.edu.zjut.xihuconference.service.ActivityQuotaService activityQuotaService;
    
    private static final String ACTIVITY_QUOTA_KEY = "activity:quota:count:";
    private static final String JOIN_LOCK_KEY = "activity:join:lock:";
    private static final String JOINED_KEY = "activity:joined:";

    /**
     * 活动报名（高并发优化版）
     * 
     * @param userId 用户ID
     * @param activityId 活动ID
     * @param sourceType 来源类型
     * @return 是否报名成功
     */
    @Override
    public boolean joinActivity(Long userId, Long activityId, String sourceType) {
        String lockKey = JOIN_LOCK_KEY + userId + ":" + activityId;
        
        try {
            // 1. 尝试获取分布式锁（防止重复报名）
            boolean locked = redisLockUtil.tryLock(lockKey, 1, 3, TimeUnit.SECONDS);
            if (!locked) {
                log.warn("报名请求过于频繁: userId={}, activityId={}", userId, activityId);
                throw new RuntimeException("请勿重复报名");
            }
            
            // 2. 检查是否已经报名（从Redis缓存查询）
            if (hasJoinedFromCache(userId, activityId)) {
                // 双重检查：如果缓存显示已报名，再从数据库确认一次
                // 防止因缓存脏数据（如数据库记录被删但缓存未清）导致用户无法报名
                boolean dbHasJoined = hasJoined(userId, activityId);
                if (dbHasJoined) {
                    log.info("用户已报名: userId={}, activityId={}", userId, activityId);
                    return true;
                } else {
                    log.warn("发现脏缓存数据(缓存有但DB无)，清除后重新报名: userId={}, activityId={}", userId, activityId);
                    // 清除脏缓存
                    String joinedKey = JOINED_KEY + activityId;
                    redisUtil.hDelete(joinedKey, userId.toString());
                    // 继续执行报名流程
                }
            }
            
            // 3. 查询活动信息
            Activity activity = activityService.getById(activityId);
            if (activity == null) {
                throw new RuntimeException("活动不存在");
            }
            
            // 4. 如果活动有名额限制，检查剩余名额
            if (activity.getMaxParticipants() != null && activity.getMaxParticipants() > 0) {
                Integer remainingQuota = activityQuotaService.getRemainingQuota(activityId);
                if (remainingQuota <= 0) {
                    log.warn("活动名额已满: activityId={}", activityId);
                    throw new RuntimeException("活动名额已满");
                }
            }
            
            // 5. 创建报名记录
            ActivityParticipation participation = new ActivityParticipation();
            participation.setUserId(userId);
            participation.setActivityId(activityId);
            participation.setSourceType(sourceType != null ? sourceType : "WEB");
            boolean saved = this.save(participation);
            
            if (saved) {
                // 6. 标记用户已报名（加入Redis缓存）
                markAsJoined(userId, activityId);
                
                // 7. 更新活动名额缓存（减少名额）
                activityQuotaService.decreaseQuota(activityId);
                
                // 8. 发送报名成功通知（异步）
                try {
                    messageProducer.sendNotificationMessage(
                        userId,
                        "报名成功",
                        "您已成功报名活动：" + activity.getTitle()
                    );
                } catch (Exception e) {
                    log.error("发送报名成功通知失败: userId={}", userId, e);
                }
                
                log.info("报名成功: userId={}, activityId={}, activity={}", 
                        userId, activityId, activity.getTitle());
                return true;
            }
            
            return false;
            
        } catch (Exception e) {
            log.error("报名失败: userId={}, activityId={}", userId, activityId, e);
            throw e;
        } finally {
            // 释放锁
            redisLockUtil.unlock(lockKey);
        }
    }



    /**
     * 从Redis缓存检查是否已报名
     */
    private boolean hasJoinedFromCache(Long userId, Long activityId) {
        String key = JOINED_KEY + activityId;
        Boolean isMember = redisUtil.hHasKey(key, userId.toString());
        
        if (Boolean.TRUE.equals(isMember)) {
            return true;
        }
        
        // 缓存未命中，从数据库查询
        boolean hasJoined = hasJoined(userId, activityId);
        if (hasJoined) {
            // 更新缓存
            markAsJoined(userId, activityId);
        }
        return hasJoined;
    }

    /**
     * 标记用户已报名（写入Redis）
     */
    private void markAsJoined(Long userId, Long activityId) {
        String key = JOINED_KEY + activityId;
        redisUtil.hSet(key, userId.toString(), System.currentTimeMillis());
        redisUtil.expire(key, 7, TimeUnit.DAYS); // 缓存7天
    }

    /**
     * 扣减活动名额（Redis原子操作）
     * 
     * @param activityId 活动ID
     * @param maxQuota 最大名额
     * @return 是否扣减成功
     */
    private boolean decrementQuota(Long activityId, Integer maxQuota) {
        String quotaKey = ACTIVITY_QUOTA_KEY + activityId;
        
        // 初始化名额（如果不存在）
        if (!redisUtil.hasKey(quotaKey)) {
            // 从数据库查询当前已报名人数
            long currentCount = this.lambdaQuery()
                    .eq(ActivityParticipation::getActivityId, activityId)
                    .count();
            long remainQuota = maxQuota - currentCount;
            
            if (remainQuota <= 0) {
                return false;
            }
            
            redisUtil.set(quotaKey, remainQuota, 24, TimeUnit.HOURS);
        }
        
        // 原子递减
        Long remainQuota = redisUtil.decrement(quotaKey);
        
        if (remainQuota < 0) {
            // 名额不足，回滚
            redisUtil.increment(quotaKey);
            return false;
        }
        
        return true;
    }

    /**
     * 回滚名额（报名失败时）
     */
    private void incrementQuota(Long activityId) {
        String quotaKey = ACTIVITY_QUOTA_KEY + activityId;
        redisUtil.increment(quotaKey);
    }

    /**
     * 获取活动剩余名额
     */
    public Long getRemainingQuota(Long activityId) {
        String quotaKey = ACTIVITY_QUOTA_KEY + activityId;
        Object quota = redisUtil.get(quotaKey);
        return quota != null ? Long.parseLong(quota.toString()) : null;
    }

    @Override
    public boolean hasJoined(Long userId, Long activityId) {
        return this.lambdaQuery()
                .eq(ActivityParticipation::getUserId, userId)
                .eq(ActivityParticipation::getActivityId, activityId)
                .exists();
    }
    
    @Override
    public java.util.List<cn.edu.zjut.xihuconference.vo.ChannelStatVO> getChannelStatistics(Long activityId) {
        // 查询该活动的所有报名记录
        java.util.List<ActivityParticipation> participations = this.lambdaQuery()
                .eq(ActivityParticipation::getActivityId, activityId)
                .list();
        
        if (participations.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        
        // 统计各渠道人数
        java.util.Map<String, Long> channelCountMap = participations.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        p -> p.getSourceType() != null ? p.getSourceType() : "WEB",
                        java.util.stream.Collectors.counting()
                ));
        
        // 总报名人数
        long totalCount = participations.size();
        
        // 渠道名称映射
        java.util.Map<String, String> channelNameMap = new java.util.HashMap<>();
        channelNameMap.put("WEB", "官网报名");
        channelNameMap.put("MP", "小程序报名");
        channelNameMap.put("QR", "二维码扫码");
        channelNameMap.put("PROMO", "推广链接");
        channelNameMap.put("OFFLINE", "线下报名");
        
        // 构建VO列表
        java.util.List<cn.edu.zjut.xihuconference.vo.ChannelStatVO> result = new java.util.ArrayList<>();
        for (java.util.Map.Entry<String, Long> entry : channelCountMap.entrySet()) {
            String channelType = entry.getKey();
            Long count = entry.getValue();
            
            cn.edu.zjut.xihuconference.vo.ChannelStatVO vo = new cn.edu.zjut.xihuconference.vo.ChannelStatVO();
            vo.setChannelType(channelType);
            vo.setChannelName(channelNameMap.getOrDefault(channelType, channelType));
            vo.setCount(count);
            vo.setPercentage(Math.round(count * 10000.0 / totalCount) / 100.0); // 保留2位小数
            
            result.add(vo);
        }
        
        // 按人数降序排列
        result.sort((a, b) -> Long.compare(b.getCount(), a.getCount()));
        
        return result;
    }
    
    @Override
    public boolean cancelActivity(Long userId, Long activityId) {
        String lockKey = JOIN_LOCK_KEY + userId + ":" + activityId;
        try {
            // 1. 获取锁
            if (!redisLockUtil.tryLock(lockKey, 1, 3, TimeUnit.SECONDS)) {
                throw new RuntimeException("操作过于频繁，请稍后再试");
            }

            // 2. 检查是否报名（数据库为准，缓存可能延迟）
            boolean hasJoined = this.lambdaQuery()
                    .eq(ActivityParticipation::getUserId, userId)
                    .eq(ActivityParticipation::getActivityId, activityId)
                    .exists();

            if (!hasJoined) {
                return false;
            }

            // 3. 删除数据库记录
            boolean removed = this.remove(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ActivityParticipation>()
                    .eq(ActivityParticipation::getUserId, userId)
                    .eq(ActivityParticipation::getActivityId, activityId));

            if (removed) {
                // 4. 清除用户报名缓存
                String joinedKey = JOINED_KEY + activityId;
                redisUtil.hDelete(joinedKey, userId.toString());

                // 5. 恢复名额（Redis）
                incrementQuota(activityId);

                // 6. 恢复名额（数据库）- 调用Service更新
                activityQuotaService.increaseQuota(activityId);

                log.info("取消报名成功: userId={}, activityId={}", userId, activityId);
                return true;
            }
            return false;

        } catch (Exception e) {
            log.error("取消报名失败: userId={}, activityId={}", userId, activityId, e);
            throw new RuntimeException("取消报名失败");
        } finally {
            redisLockUtil.unlock(lockKey);
        }
    }

    /**
     * 重置活动名额缓存（管理员操作）
     */
    public void resetActivityQuotaCache(Long activityId) {
        String quotaKey = ACTIVITY_QUOTA_KEY + activityId;
        String joinedKey = JOINED_KEY + activityId;
        
        redisUtil.delete(quotaKey);
        redisUtil.delete(joinedKey);
        
        log.info("重置活动名额缓存: activityId={}", activityId);
    }
}