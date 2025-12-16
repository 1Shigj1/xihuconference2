package cn.edu.zjut.xihuconference.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;

/**
 * 活动名额信息DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActivityQuotaDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * 活动ID
     */
    private Long activityId;
    
    /**
     * 活动总名额
     */
    private Integer totalQuota;
    
    /**
     * 已使用名额(已参与人数 + 待支付订单预留)
     */
    private Integer usedQuota;
    
    /**
     * 剩余名额
     */
    private Integer remainingQuota;
    
    /**
     * 名额使用率(%)
     */
    private Double usageRate;
    
    /**
     * 是否已满员
     */
    private Boolean isFull;
}
