package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.LotteryRecord;
import cn.edu.zjut.xihuconference.entity.Prize;
import cn.edu.zjut.xihuconference.entity.User;
import cn.edu.zjut.xihuconference.mapper.LotteryRecordMapper;
import cn.edu.zjut.xihuconference.service.LotteryRecordService;
import cn.edu.zjut.xihuconference.service.PointLogService;
import cn.edu.zjut.xihuconference.service.PrizeService;
import cn.edu.zjut.xihuconference.service.UserService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

/**
 * 抽奖记录Service实现类
 */
@Service
public class LotteryRecordServiceImpl extends ServiceImpl<LotteryRecordMapper, LotteryRecord> 
        implements LotteryRecordService {

    @Autowired
    private UserService userService;
    
    @Autowired
    private PrizeService prizeService;
    
    @Autowired
    private PointLogService pointLogService;
    
    private static final Integer LOTTERY_COST = 100; // 抽奖消耗100积分

    @Override
    @Transactional
    public Long doLottery(Long userId, Long conferenceId) {
        // 1. 检查用户积分
        User user = userService.getById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        
        if (user.getPointsBalance() < LOTTERY_COST) {
            throw new RuntimeException("积分不足");
        }
        
        // 2. 扣除积分
        pointLogService.logPoints(userId, 2, -LOTTERY_COST, "参与抽奖");
        
        // 3. 获取所有奖品
        List<Prize> prizes = prizeService.lambdaQuery()
                .eq(Prize::getConferenceId, conferenceId)
                .gt(Prize::getStock, 0) // 有库存
                .list();
        
        if (prizes.isEmpty()) {
            // 未中奖
            saveLotteryRecord(userId, null, false);
            return null;
        }
        
        // 4. 按概率抽奖
        Prize wonPrize = drawPrize(prizes);
        
        if (wonPrize != null) {
            // 中奖 - 扣库存
            wonPrize.setStock(wonPrize.getStock() - 1);
            prizeService.updateById(wonPrize);
            
            saveLotteryRecord(userId, wonPrize.getId(), true);
            return wonPrize.getId();
        } else {
            // 未中奖
            saveLotteryRecord(userId, null, false);
            return null;
        }
    }
    
    /**
     * 按概率抽取奖品（累积概率区间匹配）
     * 谢谢惠顾占30%，实际奖品按价值比例占70%
     */
    private Prize drawPrize(List<Prize> prizes) {
        Random random = new Random();
        double randomValue = random.nextDouble(); // 0.0 - 1.0
        
        // 累积概率
        double cumulativeProbability = 0.0;
        
        for (Prize prize : prizes) {
            cumulativeProbability += prize.getProbability().doubleValue();
            if (randomValue < cumulativeProbability) {
                return prize; // 中奖
            }
        }
        
        return null; // 未中奖（谢谢惠顾，概率30%）
    }
    
    /**
     * 保存抽奖记录
     */
    private void saveLotteryRecord(Long userId, Long prizeId, boolean isWin) {
        LotteryRecord record = new LotteryRecord();
        record.setUserId(userId);
        record.setPrizeId(prizeId);
        record.setIsWin(isWin);
        record.setCreateTime(LocalDateTime.now()); // 手动设置创建时间
        this.save(record);
    }
}
