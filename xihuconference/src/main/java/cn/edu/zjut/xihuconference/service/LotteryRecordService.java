package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.LotteryRecord;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 抽奖记录Service接口
 */
public interface LotteryRecordService extends IService<LotteryRecord> {
    
    /**
     * 执行抽奖
     * @param userId 用户ID
     * @param conferenceId 大会ID
     * @return 中奖奖品ID(未中奖返回null)
     */
    Long doLottery(Long userId, Long conferenceId);
}
