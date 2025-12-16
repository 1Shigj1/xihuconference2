package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.LotteryRecord;
import cn.edu.zjut.xihuconference.entity.Prize;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * 抽奖服务接口
 */
public interface LotteryService extends IService<LotteryRecord> {
    
    /**
     * 执行抽奖
     * @param userId 用户ID
     * @param conferenceId 大会ID
     * @return 中奖奖品(未中奖返回null)
     */
    Prize drawLottery(Long userId, Long conferenceId);
    
    /**
     * 获取用户抽奖记录
     * @param userId 用户ID
     * @param current 当前页
     * @param size 每页大小
     * @return 抽奖记录分页
     */
    Page<LotteryRecord> getUserLotteryRecords(Long userId, Long current, Long size);
    
    /**
     * 获取大会奖品列表
     * @param conferenceId 大会ID
     * @return 奖品列表
     */
    List<Prize> getConferencePrizes(Long conferenceId);
}
