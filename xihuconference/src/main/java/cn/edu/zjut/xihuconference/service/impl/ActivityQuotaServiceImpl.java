package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.dto.ActivityQuotaDTO;
import cn.edu.zjut.xihuconference.entity.Activity;
import cn.edu.zjut.xihuconference.entity.ActivityParticipation;
import cn.edu.zjut.xihuconference.entity.Order;
import cn.edu.zjut.xihuconference.mapper.ActivityMapper;
import cn.edu.zjut.xihuconference.mapper.ActivityParticipationMapper;
import cn.edu.zjut.xihuconference.mapper.OrderMapper;
import cn.edu.zjut.xihuconference.service.ActivityQuotaService;
import cn.edu.zjut.xihuconference.util.RedisUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 活动名额服务实现
 * 使用 Redis 缓存提升性能
 */
@Slf4j
@Service
public class ActivityQuotaServiceImpl implements ActivityQuotaService {
    
    @Autowired
    private ActivityMapper activityMapper;
    
    @Autowired
    private ActivityParticipationMapper participationMapper;
    
    @Autowired
    private OrderMapper orderMapper;
    
    @Autowired
    private RedisUtil redisUtil;
    
    // Redis Key 前缀
    private static final String QUOTA_CACHE_KEY = "activity:quota:";
    private static final String QUOTA_LOCK_KEY = "activity:quota:lock:";
    
    // 缓存过期时间(5分钟)
    private static final long CACHE_EXPIRE_SECONDS = 300;

    @Override
    public Integer getRemainingQuota(Long activityId) {
        ActivityQuotaDTO detail = getQuotaDetail(activityId);
        return detail != null ? detail.getRemainingQuota() : 0;
    }

    @Override
    public ActivityQuotaDTO getQuotaDetail(Long activityId) {
        // 1. 尝试从缓存获取
        String cacheKey = QUOTA_CACHE_KEY + activityId;
        Object cached = redisUtil.get(cacheKey);
        
        if (cached != null && cached instanceof ActivityQuotaDTO) {
            log.debug("从缓存获取活动名额: activityId={}", activityId);
            return (ActivityQuotaDTO) cached;
        }
        
        // 2. 缓存未命中,从数据库计算
        ActivityQuotaDTO quota = calculateQuotaFromDB(activityId);
        
        // 3. 存入缓存
        if (quota != null) {
            redisUtil.set(cacheKey, quota, CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
            log.debug("计算并缓存活动名额: activityId={}, remaining={}", activityId, quota.getRemainingQuota());
        }
        
        return quota;
    }

    @Override
    public List<ActivityQuotaDTO> batchGetQuotaDetails(List<Long> activityIds) {
        List<ActivityQuotaDTO> result = new ArrayList<>();
        
        for (Long activityId : activityIds) {
            ActivityQuotaDTO quota = getQuotaDetail(activityId);
            if (quota != null) {
                result.add(quota);
            }
        }
        
        return result;
    }

    @Override
    public boolean decreaseQuota(Long activityId) {
        String cacheKey = QUOTA_CACHE_KEY + activityId;
        String lockKey = QUOTA_LOCK_KEY + activityId;
        
        try {
            // 使用分布式锁保证并发安全
            boolean locked = redisUtil.setIfAbsent(lockKey, "1", 10, TimeUnit.SECONDS);
            
            if (!locked) {
                log.warn("获取名额锁失败: activityId={}", activityId);
                return false;
            }
            
            // 清除缓存,强制下次重新计算
            redisUtil.del(cacheKey);
            
            log.info("减少活动名额,清除缓存: activityId={}", activityId);
            return true;
            
        } catch (Exception e) {
            log.error("减少活动名额失败: activityId={}", activityId, e);
            return false;
        } finally {
            redisUtil.del(lockKey);
        }
    }

    @Override
    public boolean increaseQuota(Long activityId) {
        String cacheKey = QUOTA_CACHE_KEY + activityId;
        String lockKey = QUOTA_LOCK_KEY + activityId;
        
        try {
            // 使用分布式锁保证并发安全
            boolean locked = redisUtil.setIfAbsent(lockKey, "1", 10, TimeUnit.SECONDS);
            
            if (!locked) {
                log.warn("获取名额锁失败: activityId={}", activityId);
                return false;
            }
            
            // 清除缓存,强制下次重新计算
            redisUtil.del(cacheKey);
            
            log.info("增加活动名额,清除缓存: activityId={}", activityId);
            return true;
            
        } catch (Exception e) {
            log.error("增加活动名额失败: activityId={}", activityId, e);
            return false;
        } finally {
            redisUtil.del(lockKey);
        }
    }

    @Override
    public void refreshQuotaCache(Long activityId) {
        String cacheKey = QUOTA_CACHE_KEY + activityId;
        
        // 重新计算并更新缓存
        ActivityQuotaDTO quota = calculateQuotaFromDB(activityId);
        if (quota != null) {
            redisUtil.set(cacheKey, quota, CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
            log.info("刷新活动名额缓存: activityId={}, remaining={}", activityId, quota.getRemainingQuota());
        }
    }

    @Override
    public void clearQuotaCache(Long activityId) {
        String cacheKey = QUOTA_CACHE_KEY + activityId;
        redisUtil.del(cacheKey);
        log.info("清除活动名额缓存: activityId={}", activityId);
    }
    
    /**
     * 从数据库计算活动名额
     */
    private ActivityQuotaDTO calculateQuotaFromDB(Long activityId) {
        // 1. 查询活动信息
        Activity activity = activityMapper.selectById(activityId);
        if (activity == null || activity.getMaxParticipants() == null) {
            log.warn("活动不存在或未设置名额限制: activityId={}", activityId);
            return null;
        }
        
        Integer totalQuota = activity.getMaxParticipants();
        
        // 2. 统计已参与人数
        Long participantCount = participationMapper.selectCount(
            new LambdaQueryWrapper<ActivityParticipation>()
                .eq(ActivityParticipation::getActivityId, activityId)
        );
        
        // 3. 统计待支付订单(预留名额)
        Long pendingOrderCount = orderMapper.selectCount(
            new LambdaQueryWrapper<Order>()
                .eq(Order::getActivityId, activityId)
                .eq(Order::getStatus, 0) // 仅统计待支付订单，已支付订单已在participation中统计
        );
        
        // 4. 计算已使用名额
        Integer usedQuota = (int) (participantCount + pendingOrderCount);
        
        // 5. 计算剩余名额
        Integer remainingQuota = Math.max(0, totalQuota - usedQuota);
        
        // 6. 计算使用率
        Double usageRate = totalQuota > 0 ? (usedQuota * 100.0 / totalQuota) : 0.0;
        
        // 7. 构建返回对象
        return ActivityQuotaDTO.builder()
            .activityId(activityId)
            .totalQuota(totalQuota)
            .usedQuota(usedQuota)
            .remainingQuota(remainingQuota)
            .usageRate(Math.round(usageRate * 100.0) / 100.0) // 保留两位小数
            .isFull(remainingQuota <= 0)
            .build();
    }
}
