package cn.edu.zjut.xihuconference.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 渠道统计VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChannelStatVO {
    /**
     * 渠道类型: WEB, MP, QR, PROMO, OFFLINE
     */
    private String channelType;
    
    /**
     * 渠道名称
     */
    private String channelName;
    
    /**
     * 报名人数
     */
    private Long count;
    
    /**
     * 占比百分比(保留2位小数)
     */
    private Double percentage;
}
