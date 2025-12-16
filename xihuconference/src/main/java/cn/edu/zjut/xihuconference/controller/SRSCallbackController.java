package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.service.SRSService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * SRS 回调控制器
 * 处理 SRS 服务器的推流/断流等回调事件
 */
@Slf4j
@RestController
@RequestMapping("/api/srs/callback")
public class SRSCallbackController {

    @Autowired
    private SRSService srsService;
    
    /**
     * SRS 回调请求数据结构
     */
    @Data
    public static class SrsCallbackRequest {
        private String serverId;
        private String serviceId;
        private String action;
        private String clientId;
        private String ip;
        private String vhost;
        private String app;
        private String tcUrl;
        private String stream;
        private String param;
        private String streamUrl;
        private String streamId;
    }

    /**
     * 推流回调 - 当主播开始推流时，SRS会调用此接口
     * SRS 发送的是 JSON 格式的请求体
     */
    @PostMapping("/on_publish")
    public int onPublish(@RequestBody SrsCallbackRequest request) {
        
        log.info("收到SRS推流回调: app={}, stream={}, tcUrl={}, param={}", 
                request.getApp(), request.getStream(), request.getTcUrl(), request.getParam());
        
        String app = request.getApp();
        String stream = request.getStream();
        String param = request.getParam();
        
        try {
            // 从流名称中提取 liveId（格式：stream_123）
            if (stream != null && stream.startsWith("stream_")) {
                String liveIdStr = stream.substring(7);  // 去掉 "stream_" 前缀
                Long liveId = Long.parseLong(liveIdStr);
                
                // 从 param 参数中提取推流密钥
                String streamKey = extractKeyFromParam(param);
                
                log.info("提取的推流密钥: liveId={}, key={}", liveId, streamKey);
                
                // 验证推流密钥
                if (streamKey == null || !srsService.validateStreamKey(liveId, streamKey)) {
                    log.warn("推流密钥验证失败: liveId={}, key={}", liveId, streamKey);
                    return 1;  // 拒绝推流
                }
                
                log.info("推流密钥验证成功: liveId={}, 开始启动直播", liveId);
                
                // 启动直播（更新状态、启动HLS监控）
                boolean success = srsService.startStream(liveId);
                
                if (success) {
                    log.info("直播启动成功: liveId={}", liveId);
                    return 0;  // 返回0表示允许推流
                } else {
                    log.warn("直播启动失败: liveId={}", liveId);
                    return 1;  // 返回非0拒绝推流
                }
            } else {
                log.warn("无效的流名称格式: {}", stream);
                return 1;  // 拒绝推流
            }
        } catch (Exception e) {
            log.error("处理推流回调失败", e);
            return 1;  // 出错时拒绝推流（保护直播安全）
        }
    }
    
    /**
     * 从 param 参数中提取 key
     * 例如: ?key=abc123 或 ?key=abc123_60
     */
    private String extractKeyFromParam(String param) {
        if (param == null || param.isEmpty()) {
            return null;
        }
        
        try {
            // 移除开头的 ?
            String cleanParam = param.startsWith("?") ? param.substring(1) : param;
            
            // 解析参数
            if (cleanParam.contains("key=")) {
                String[] parts = cleanParam.split("key=");
                if (parts.length > 1) {
                    // 获取key值（可能后面还有其他参数）
                    String keyPart = parts[1];
                    int ampIndex = keyPart.indexOf('&');
                    return ampIndex > 0 ? keyPart.substring(0, ampIndex) : keyPart;
                }
            }
        } catch (Exception e) {
            log.error("提取key失败: param={}", param, e);
        }
        
        return null;
    }

    /**
     * 断流回调 - 当主播停止推流时，SRS会调用此接口
     * 注意：这里不应该调用stopStream结束直播，因为：
     * 1. 主播可能只是临时断线，还会重新推流
     * 2. 直播应该由管理员手动结束
     */
    @PostMapping("/on_unpublish")
    public int onUnpublish(@RequestBody SrsCallbackRequest request) {
        
        String app = request.getApp();
        String stream = request.getStream();
        
        log.info("收到SRS断流回调: app={}, stream={}", app, stream);
        
        try {
            if (stream != null && stream.startsWith("stream_")) {
                String liveIdStr = stream.substring(7);
                Long liveId = Long.parseLong(liveIdStr);
                
                log.info("主播断流: liveId={} （不自动结束直播，等待管理员操作）", liveId);
            }
        } catch (Exception e) {
            log.error("处理断流回调失败", e);
        }
        
        return 0;  // 总是返回0
    }
}
