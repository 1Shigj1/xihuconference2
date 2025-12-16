package cn.edu.zjut.xihuconference.service;

import cn.edu.zjut.xihuconference.dto.LiveStreamDTO;
import com.alibaba.fastjson.JSONObject;

import java.util.List;

/**
 * SRS 流媒体服务接口
 */
public interface SRSService {
    
    /**
     * 创建直播流
     * @param request 直播流创建请求
     * @return 直播流信息（包含推流地址、播放地址）
     */
    LiveStreamDTO createLiveStream(LiveStreamDTO request);
    
    /**
     * 获取直播流信息
     * @param liveId 直播ID
     * @return 直播流信息
     */
    LiveStreamDTO getStreamInfo(Long liveId);
    
    /**
     * 开始直播（更新状态）
     * @param liveId 直播ID
     * @return 是否成功
     */
    boolean startStream(Long liveId);
    
    /**
     * 结束直播
     * @param liveId 直播ID
     * @return 是否成功
     */
    boolean stopStream(Long liveId);
    
    /**
     * 获取在线直播列表
     * @return 直播列表
     */
    List<LiveStreamDTO> getOnlineStreams();
    
    /**
     * 获取直播统计信息（观看人数、流量等）
     * @param liveId 直播ID
     * @return 统计信息
     */
    JSONObject getLiveStats(Long liveId);
    
    /**
     * 验证推流密钥
     * @param liveId 直播ID
     * @param streamKey 推流密钥
     * @return 是否有效
     */
    boolean validateStreamKey(Long liveId, String streamKey);
    
    /**
     * 获取直播录制文件列表
     * @param liveId 直播ID
     * @return 录制文件列表
     */
    List<String> getRecordedFiles(Long liveId);
    
    /**
     * 更新直播信息
     * @param liveId 直播ID
     * @param request 更新请求
     * @return 是否成功
     */
    boolean updateLive(Long liveId, LiveStreamDTO request);
    
    /**
     * 删除直播（管理员功能）
     * @param liveId 直播ID
     * @return 是否成功
     */
    boolean deleteLive(Long liveId);
}
