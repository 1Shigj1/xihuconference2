package cn.edu.zjut.xihuconference.dto;

import lombok.Data;
import java.io.Serializable;

/**
 * 直播流数据传输对象
 */
@Data
public class LiveStreamDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * 直播ID（对应 live_replays 表的 id）
     */
    private Long liveId;
    
    /**
     * 会议ID
     */
    private Long conferenceId;
    
    /**
     * 议程ID
     */
    private Long agendaId;
    
    /**
     * 直播标题
     */
    private String title;
    
    /**
     * 封面图片URL（MinIO地址）
     */
    private String coverImg;
    
    /**
     * 推流密钥（用于验证）
     */
    private String streamKey;
    
    /**
     * RTMP 推流地址
     */
    private String rtmpPushUrl;
    
    /**
     * RTMP 播放地址
     */
    private String rtmpPlayUrl;
    
    /**
     * HLS 播放地址（M3U8）
     */
    private String hlsPlayUrl;
    
    /**
     * HTTP-FLV 播放地址
     */
    private String flvPlayUrl;
    
    /**
     * 直播状态（0=未开始, 1=直播中, 2=已结束）
     */
    private Integer status;
    
    /**
     * 观看人数
     */
    private Integer viewerCount;
}
