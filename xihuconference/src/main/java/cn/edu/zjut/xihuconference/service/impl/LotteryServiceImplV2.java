package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.LotteryRecord;
import cn.edu.zjut.xihuconference.entity.Prize;
import cn.edu.zjut.xihuconference.mapper.LotteryRecordMapper;
import cn.edu.zjut.xihuconference.mapper.PrizeMapper;
import cn.edu.zjut.xihuconference.service.LotteryService;
import cn.edu.zjut.xihuconference.service.MessageProducerService;
import cn.edu.zjut.xihuconference.service.PointService;
import cn.edu.zjut.xihuconference.util.RedisLockUtil;
import cn.edu.zjut.xihuconference.util.RedisUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * 抽奖服务实现（高并发优化版）
 */
@Slf4j
@Service("lotteryServiceV2")
public class LotteryServiceImplV2 extends ServiceImpl<LotteryRecordMapper, LotteryRecord> implements LotteryService {

    @Autowired
    private PrizeMapper prizeMapper;
    
    @Autowired
    private PointService pointService;
    
    @Autowired
    private RedisUtil redisUtil;
    
    @Autowired
    private RedisLockUtil redisLockUtil;
    
    @Autowired
    private MessageProducerService messageProducerService;
    
    private static final Integer LOTTERY_COST = 100;
    private static final Random random = new Random();
    private static final String PRIZE_STOCK_KEY = "lottery:prize:stock:";
    private static final String LOTTERY_LOCK_KEY = "lottery:lock:";

    /**
     * 抽奖（高并发优化版）
     * 使用分布式锁防止超卖
     * 使用Redis缓存奖品库存
     */
    @Transactional(rollbackFor = Exception.class)
    @Override
    public Prize drawLottery(Long userId, Long conferenceId) {
        String lockKey = LOTTERY_LOCK_KEY + userId;
        RLock lock = null;
        
        try {
            // 尝试获取分布式锁，防止同一用户重复抽奖
            boolean locked = redisLockUtil.tryLock(lockKey, 1, 5, TimeUnit.SECONDS);
            if (!locked) {
                throw new RuntimeException("抽奖请求过于频繁，请稍后再试");
            }
            
            // 检查积分
            Integer userPoints = pointService.getUserPoints(userId);
            if (userPoints < LOTTERY_COST) {
                throw new RuntimeException("积分不足，需要" + LOTTERY_COST + "积分");
            }
            
            // 扣除积分
            boolean deducted = pointService.deductPoints(userId, LOTTERY_COST, "抽奖消费");
            if (!deducted) {
                throw new RuntimeException("积分扣除失败");
            }
            
            // 从缓存获取奖品列表
            List<Prize> prizes = getPrizesFromCache(conferenceId);
            
            if (prizes.isEmpty()) {
                // 未中奖
                saveLotteryRecord(userId, null, false);
                return null;
            }
            
            // 抽奖算法
            Prize wonPrize = selectPrizeByProbability(prizes);
            
            if (wonPrize != null) {
                // 使用Redis扣减库存（原子操作）
                String stockKey = PRIZE_STOCK_KEY + wonPrize.getId();
                Long remainStock = redisUtil.decrement(stockKey);
                
                if (remainStock < 0) {
                    // 库存不足，回滚
                    redisUtil.increment(stockKey);
                    log.warn("奖品库存不足: prizeId={}", wonPrize.getId());
                    saveLotteryRecord(userId, null, false);
                    return null;
                }
                
                // 更新数据库库存（异步）
                updatePrizeStockAsync(wonPrize.getId());
                
                // 记录中奖
                saveLotteryRecord(userId, wonPrize.getId(), true);
                
                // 发送中奖通知（异步）
                messageProducerService.sendNotificationMessage(
                    userId, 
                    "中奖通知", 
                    "恭喜您抽中：" + wonPrize.getName()
                );
                
                return wonPrize;
            } else {
                // 未中奖
                saveLotteryRecord(userId, null, false);
                return null;
            }
            
        } catch (Exception e) {
            log.error("抽奖失败: userId={}, conferenceId={}", userId, conferenceId, e);
            throw e;
        } finally {
            // 释放锁
            redisLockUtil.unlock(lockKey);
        }
    }

    /**
     * 从缓存获取奖品列表
     */
    @Cacheable(value = "prizes", key = "#conferenceId")
    public List<Prize> getPrizesFromCache(Long conferenceId) {
        List<Prize> prizes = prizeMapper.selectList(null).stream()
                .filter(p -> p.getConferenceId().equals(conferenceId))
                .filter(p -> {
                    // 从Redis获取实时库存
                    String stockKey = PRIZE_STOCK_KEY + p.getId();
                    Object stock = redisUtil.get(stockKey);
                    if (stock == null) {
                        // 缓存中没有，初始化
                        redisUtil.set(stockKey, p.getStock(), 24, TimeUnit.HOURS);
                        return p.getStock() > 0;
                    }
                    return Integer.parseInt(stock.toString()) > 0;
                })
                .toList();
        
        return prizes;
    }

    /**
     * 基于概率选择奖品
     */
    private Prize selectPrizeByProbability(List<Prize> prizes) {
        double randomValue = random.nextDouble();
        double cumulativeProbability = 0.0;
        
        for (Prize prize : prizes) {
            cumulativeProbability += prize.getProbability().doubleValue();
            if (randomValue <= cumulativeProbability) {
                return prize;
            }
        }
        
        return null;
    }

    /**
     * 异步更新数据库库存
     */
    private void updatePrizeStockAsync(Long prizeId) {
        new Thread(() -> {
            try {
                Prize prize = prizeMapper.selectById(prizeId);
                if (prize != null && prize.getStock() > 0) {
                    prize.setStock(prize.getStock() - 1);
                    prizeMapper.updateById(prize);
                }
            } catch (Exception e) {
                log.error("更新奖品库存失败: prizeId={}", prizeId, e);
            }
        }).start();
    }

    /**
     * 保存抽奖记录
     */
    private void saveLotteryRecord(Long userId, Long prizeId, boolean isWin) {
        LotteryRecord record = new LotteryRecord();
        record.setUserId(userId);
        record.setPrizeId(prizeId);
        record.setIsWin(isWin);
        save(record);
    }

    @Override
    public Page<LotteryRecord> getUserLotteryRecords(Long userId, Long current, Long size) {
        Page<LotteryRecord> page = new Page<>(current, size);
        return lambdaQuery()
                .eq(LotteryRecord::getUserId, userId)
                .orderByDesc(LotteryRecord::getCreateTime)
                .page(page);
    }

    @Override
    @Cacheable(value = "conference_prizes", key = "#conferenceId")
    public List<Prize> getConferencePrizes(Long conferenceId) {
        return prizeMapper.selectList(null).stream()
                .filter(p -> p.getConferenceId().equals(conferenceId))
                .toList();
    }

    /**
     * 清除奖品缓存
     */
    @CacheEvict(value = {"prizes", "conference_prizes"}, allEntries = true)
    public void clearPrizeCache() {
        log.info("清除奖品缓存");
    }
}
