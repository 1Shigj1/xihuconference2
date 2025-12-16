package cn.edu.zjut.xihuconference.service.impl;

import cn.edu.zjut.xihuconference.entity.Prize;
import cn.edu.zjut.xihuconference.mapper.PrizeMapper;
import cn.edu.zjut.xihuconference.service.PrizeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 奖品Service实现类
 */
@Service
public class PrizeServiceImpl extends ServiceImpl<PrizeMapper, Prize> 
        implements PrizeService {
    
    // 谢谢惠顾所占比例
    private static final double NO_PRIZE_PROBABILITY = 0.30; // 30%
    // 实际奖品所占比例
    private static final double ACTUAL_PRIZE_PROBABILITY = 0.70; // 70%
    
    @Override
    @Transactional
    public void recalculateProbabilities(Long conferenceId) {
        // 1. 获取该大会的所有奖品
        List<Prize> prizes = this.lambdaQuery()
                .eq(Prize::getConferenceId, conferenceId)
                .list();
        
        if (prizes.isEmpty()) {
            return;
        }
        
        // 2. 计算奖品总价值
        int totalValue = prizes.stream()
                .mapToInt(prize -> prize.getValue() != null ? prize.getValue() : 0)
                .sum();
        
        if (totalValue == 0) {
            // 如果总价值为0，则平均分配概率70%
            BigDecimal averageProbability = BigDecimal.valueOf(ACTUAL_PRIZE_PROBABILITY)
                    .divide(BigDecimal.valueOf(prizes.size()), 4, RoundingMode.HALF_UP);
            
            for (Prize prize : prizes) {
                prize.setProbability(averageProbability);
                this.updateById(prize);
            }
            return;
        }
        
        // 3. 按比例计算每个奖品的概率
        for (Prize prize : prizes) {
            int prizeValue = prize.getValue() != null ? prize.getValue() : 0;
            // 概率 = (奖品价值 / 总价值) * 70%
            double probability = (double) prizeValue / totalValue * ACTUAL_PRIZE_PROBABILITY;
            prize.setProbability(BigDecimal.valueOf(probability).setScale(4, RoundingMode.HALF_UP));
            this.updateById(prize);
        }
    }
    
    @Override
    @Transactional
    public boolean saveAndRecalculate(Prize prize) {
        // 1. 保存奖品
        boolean saved = this.save(prize);
        
        if (saved) {
            // 2. 重新计算该大会的所有奖品概率
            recalculateProbabilities(prize.getConferenceId());
        }
        
        return saved;
    }
    
    @Override
    @Transactional
    public boolean updateAndRecalculate(Prize prize) {
        // 1. 更新奖品
        boolean updated = this.updateById(prize);
        
        if (updated) {
            // 2. 重新计算该大会的所有奖品概率
            recalculateProbabilities(prize.getConferenceId());
        }
        
        return updated;
    }
}
