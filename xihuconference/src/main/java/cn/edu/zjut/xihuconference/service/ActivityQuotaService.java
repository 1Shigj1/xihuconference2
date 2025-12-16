package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.dto.ActivityQuotaDTO;
import java.util.List;

/**
 * 活动名额服务
 * 负责计算和缓存活动剩余名额
 */
public interface ActivityQuotaService {
    
    /**
     * 获取活动剩余名额
     * @param activityId 活动ID
     * @return 剩余名额数量
     */
    Integer getRemainingQuota(Long activityId);
    
    /**
     * 获取活动名额详情(包含总数、已用、剩余)
     * @param activityId 活动ID
     * @return 名额详情
     */
    ActivityQuotaDTO getQuotaDetail(Long activityId);
    
    /**
     * 批量获取活动剩余名额
     * @param activityIds 活动ID列表
     * @return 活动ID -> 剩余名额的映射
     */
    List<ActivityQuotaDTO> batchGetQuotaDetails(List<Long> activityIds);
    
    /**
     * 减少活动名额(用户参与活动时调用)
     * @param activityId 活动ID
     * @return 是否成功
     */
    boolean decreaseQuota(Long activityId);
    
    /**
     * 增加活动名额(取消参与或订单超时时调用)
     * @param activityId 活动ID
     * @return 是否成功
     */
    boolean increaseQuota(Long activityId);
    
    /**
     * 刷新活动名额缓存
     * @param activityId 活动ID
     */
    void refreshQuotaCache(Long activityId);
    
    /**
     * 清除活动名额缓存
     * @param activityId 活动ID
     */
    void clearQuotaCache(Long activityId);
}
