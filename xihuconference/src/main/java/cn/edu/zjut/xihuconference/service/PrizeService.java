package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.Prize;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 奖品Service接口
 */
public interface PrizeService extends IService<Prize> {
    
    /**
     * 重新计算并更新所有奖品的中奖概率
     * 根据奖品价值计算，实际奖品占70%，谢谢惠顾30%
     * @param conferenceId 大会ID
     */
    void recalculateProbabilities(Long conferenceId);
    
    /**
     * 保存奖品并自动重新计算所有奖品概率
     * @param prize 奖品对象
     * @return 是否成功
     */
    boolean saveAndRecalculate(Prize prize);
    
    /**
     * 更新奖品并自动重新计算所有奖品概率
     * @param prize 奖品对象
     * @return 是否成功
     */
    boolean updateAndRecalculate(Prize prize);
}
