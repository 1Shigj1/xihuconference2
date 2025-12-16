package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.PointLog;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * 积分服务接口
 */
public interface PointService extends IService<PointLog> {
    
    /**
     * 增加积分
     * @param userId 用户ID
     * @param changeType 变动类型(1=签到, 2=抽奖, 3=分享)
     * @param amount 积分数量
     * @param description 描述
     * @return 是否成功
     */
    boolean addPoints(Long userId, Integer changeType, Integer amount, String description);
    
    /**
     * 扣除积分
     * @param userId 用户ID
     * @param amount 积分数量
     * @param description 描述
     * @return 是否成功
     */
    boolean deductPoints(Long userId, Integer amount, String description);
    
    /**
     * 获取用户积分余额
     * @param userId 用户ID
     * @return 积分余额
     */
    Integer getUserPoints(Long userId);
    
    /**
     * 获取用户积分流水
     * @param userId 用户ID
     * @param current 当前页
     * @param size 每页大小
     * @return 积分流水分页
     */
    Page<PointLog> getUserPointLogs(Long userId, Long current, Long size);
    
    /**
     * 每日签到
     * @param userId 用户ID
     * @return 是否成功
     */
    boolean dailyCheckIn(Long userId);
}
