package cn.edu.zjut.xihuconference.config;

import cn.edu.zjut.xihuconference.entity.Prize;
import cn.edu.zjut.xihuconference.service.PrizeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * 应用启动时自动初始化奖品概率
 */
@Slf4j
@Component
public class PrizeInitializer implements ApplicationRunner {

    @Autowired
    private PrizeService prizeService;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        log.info("开始检查并初始化奖品概率...");
        
        try {
            // 获取所有奖品
            List<Prize> allPrizes = prizeService.list();
            
            if (allPrizes.isEmpty()) {
                log.info("数据库中没有奖品数据，跳过概率初始化");
                return;
            }
            
            // 检查是否有概率为0的奖品
            boolean needsRecalculation = allPrizes.stream()
                    .anyMatch(prize -> prize.getProbability() == null 
                            || prize.getProbability().compareTo(BigDecimal.ZERO) == 0);
            
            if (needsRecalculation) {
                log.info("发现概率为0的奖品，开始自动计算概率...");
                
                // 按大会分组重新计算
                allPrizes.stream()
                        .map(Prize::getConferenceId)
                        .distinct()
                        .forEach(conferenceId -> {
                            log.info("正在计算大会ID={}的奖品概率", conferenceId);
                            prizeService.recalculateProbabilities(conferenceId);
                        });
                
                log.info("奖品概率初始化完成！");
                
                // 打印概率信息
                List<Prize> updatedPrizes = prizeService.list();
                updatedPrizes.forEach(prize -> 
                    log.info("奖品：{} (价值:{}) -> 中奖概率: {}%", 
                        prize.getName(), 
                        prize.getValue(), 
                        prize.getProbability().multiply(BigDecimal.valueOf(100)))
                );
            } else {
                log.info("奖品概率已存在，无需重新计算");
            }
            
        } catch (Exception e) {
            log.error("初始化奖品概率时发生错误", e);
        }
    }
}
