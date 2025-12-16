package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.PointLog;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 积分流水Service接口
 */
public interface PointLogService extends IService<PointLog> {
    
    /**
     * 记录积分变动
     * @param userId 用户ID
     * @param changeType 变动类型(1=签到, 2=抽奖, 3=分享)
     * @param amount 变动积分
     * @param description 描述
     * @return 是否成功
     */
    boolean logPoints(Long userId, Integer changeType, Integer amount, String description);
}
