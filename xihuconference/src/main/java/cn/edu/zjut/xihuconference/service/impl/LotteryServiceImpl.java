package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.LotteryRecord;
import cn.edu.zjut.xihuconference.entity.Prize;
import cn.edu.zjut.xihuconference.mapper.LotteryRecordMapper;
import cn.edu.zjut.xihuconference.mapper.PrizeMapper;
import cn.edu.zjut.xihuconference.service.LotteryService;
import cn.edu.zjut.xihuconference.service.PointService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Random;

/**
 * 抽奖服务实现
 */
@Service
public class LotteryServiceImpl extends ServiceImpl<LotteryRecordMapper, LotteryRecord> implements LotteryService {

    @Autowired
    private PrizeMapper prizeMapper;
    
    @Autowired
    private PointService pointService;
    
    private static final Integer LOTTERY_COST = 100; // 每次抽奖消耗100积分
    private static final Random random = new Random();

    @Transactional
    @Override
    public Prize drawLottery(Long userId, Long conferenceId) {
        // 检查积分是否足够
        Integer userPoints = pointService.getUserPoints(userId);
        if (userPoints < LOTTERY_COST) {
            throw new RuntimeException("积分不足，需要" + LOTTERY_COST + "积分");
        }
        
        // 扣除积分
        boolean deducted = pointService.deductPoints(userId, LOTTERY_COST, "抽奖消费");
        if (!deducted) {
            throw new RuntimeException("积分扣除失败");
        }
        
        // 获取大会所有奖品
        List<Prize> prizes = prizeMapper.selectList(
            prizeMapper.selectList(null).stream()
                .filter(p -> p.getConferenceId().equals(conferenceId) && p.getStock() > 0)
                .toList()
                .isEmpty() ? null : 
                prizeMapper.selectList(null).stream()
                    .filter(p -> p.getConferenceId().equals(conferenceId) && p.getStock() > 0)
                    .collect(java.util.stream.Collectors.toList())
                    .isEmpty() ? null : null
        );
        
        // 简化：直接查询
        prizes = prizeMapper.selectList(null);
        prizes = prizes.stream()
                .filter(p -> p.getConferenceId().equals(conferenceId) && p.getStock() > 0)
                .toList();
        
        if (prizes.isEmpty()) {
            // 没有奖品，记录未中奖
            LotteryRecord record = new LotteryRecord();
            record.setUserId(userId);
            record.setPrizeId(null);
            record.setIsWin(false);
            save(record);
            return null;
        }
        
        // 抽奖逻辑：基于概率
        double randomValue = random.nextDouble();
        double cumulativeProbability = 0.0;
        
        Prize wonPrize = null;
        for (Prize prize : prizes) {
            cumulativeProbability += prize.getProbability().doubleValue();
            if (randomValue <= cumulativeProbability) {
                wonPrize = prize;
                break;
            }
        }
        
        // 记录抽奖结果
        LotteryRecord record = new LotteryRecord();
        record.setUserId(userId);
        
        if (wonPrize != null) {
            // 中奖
            record.setPrizeId(wonPrize.getId());
            record.setIsWin(true);
            
            // 减少库存
            wonPrize.setStock(wonPrize.getStock() - 1);
            prizeMapper.updateById(wonPrize);
        } else {
            // 未中奖
            record.setPrizeId(null);
            record.setIsWin(false);
        }
        
        save(record);
        return wonPrize;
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
    public List<Prize> getConferencePrizes(Long conferenceId) {
        return prizeMapper.selectList(null).stream()
                .filter(p -> p.getConferenceId().equals(conferenceId))
                .toList();
    }
}
