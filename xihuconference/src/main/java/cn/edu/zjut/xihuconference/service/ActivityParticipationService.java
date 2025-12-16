package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.entity.ActivityParticipation;
import cn.edu.zjut.xihuconference.vo.ChannelStatVO;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * 活动参与Service接口
 */
public interface ActivityParticipationService extends IService<ActivityParticipation> {
    
    /**
     * 报名活动
     * @param userId 用户ID
     * @param activityId 活动ID
     * @param sourceType 来源(WEB/MP/QR/PROMO/OFFLINE)
     * @return 是否成功
     */
    boolean joinActivity(Long userId, Long activityId, String sourceType);
    
    /**
     * 检查用户是否已参与活动
     * @param userId 用户ID
     * @param activityId 活动ID
     * @return 是否已参与
     */
    boolean hasJoined(Long userId, Long activityId);
    
    /**
     * 获取活动的渠道报名统计数据
     * @param activityId 活动ID
     * @return 各渠道统计列表
     */
    List<ChannelStatVO> getChannelStatistics(Long activityId);

    /**
     * 取消报名
     * @param userId 用户ID
     * @param activityId 活动ID
     * @return 是否成功
     */
    boolean cancelActivity(Long userId, Long activityId);
}
