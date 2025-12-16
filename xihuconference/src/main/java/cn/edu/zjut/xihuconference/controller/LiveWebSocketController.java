package cn.edu.zjut.xihuconference.controller;

import cn.edu.zjut.xihuconference.dto.LiveInteractionMessage;
import cn.edu.zjut.xihuconference.service.InteractionLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
@Slf4j
public class LiveWebSocketController {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private InteractionLogService interactionLogService;

    private static final String LIVE_LIKES_KEY = "live:likes:";
    private static final String LIVE_VIEWERS_KEY = "live:viewers:";

    /**
     * 处理直播间互动消息
     * 客户端发送 destination: /app/live/interaction
     */
    @MessageMapping("/live/interaction")
    public void handleInteraction(@Payload LiveInteractionMessage message) {
        log.info("收到互动消息: {}", message);
        
        Long liveId = message.getLiveId();
        if (liveId == null) return;

        message.setTimestamp(System.currentTimeMillis());

        switch (message.getType()) {
            case "LIKE":
                handleLike(message);
                break;
            case "CHAT":
                handleChat(message);
                break;
            case "JOIN":
                handleJoin(message);
                break;
            case "LEAVE":
                handleLeave(message);
                break;
        }
    }

    private void handleLike(LiveInteractionMessage message) {
        String key = LIVE_LIKES_KEY + message.getLiveId();
        int count = message.getCount() != null ? message.getCount() : 1;
        
        // 更新 Redis 计数
        Long totalLikes = redisTemplate.opsForValue().increment(key, count);
        
        // 广播点赞消息
        message.setLikeCount(totalLikes != null ? totalLikes.intValue() : 0);
        messagingTemplate.convertAndSend("/topic/live/" + message.getLiveId(), message);
    }

    private void handleChat(LiveInteractionMessage message) {
        // 广播聊天消息
        messagingTemplate.convertAndSend("/topic/live/" + message.getLiveId(), message);
        
        // 保存聊天记录
        if (message.getUserId() != null) {
            interactionLogService.recordChat(message.getLiveId(), message.getUserId(), message.getContent());
        }
    }

    private void handleJoin(LiveInteractionMessage message) {
        String key = LIVE_VIEWERS_KEY + message.getLiveId();
        redisTemplate.opsForValue().increment(key);
        
        // 广播加入消息
        messagingTemplate.convertAndSend("/topic/live/" + message.getLiveId(), message);
    }

    private void handleLeave(LiveInteractionMessage message) {
        String key = LIVE_VIEWERS_KEY + message.getLiveId();
        redisTemplate.opsForValue().decrement(key);
        
        // 广播离开消息
        messagingTemplate.convertAndSend("/topic/live/" + message.getLiveId(), message);
    }
}