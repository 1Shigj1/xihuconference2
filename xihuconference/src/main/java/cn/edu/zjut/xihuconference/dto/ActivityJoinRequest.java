package cn.edu.zjut.xihuconference.dto;

import lombok.Data;

/**
 * 活动报名请求
 */
@Data
public class ActivityJoinRequest {
    private Long activityId;
    private Long userId;
    
    /**
     * 报名来源渠道: WEB(官网), MP(小程序), QR(二维码扫码), PROMO(推广链接), OFFLINE(线下)
     * 默认为WEB
     */
    private String sourceType = "WEB";
    
    /**
     * 推荐码/推广码(可选)，用于更精细的渠道追踪
     * 例如: PROMO_2025_SPRING, QR_POSTER_001
     */
    private String referralCode;
}
